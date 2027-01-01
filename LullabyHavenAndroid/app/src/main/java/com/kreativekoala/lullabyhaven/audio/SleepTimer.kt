package com.kreativekoala.lullabyhaven.audio

import android.content.Context
import android.os.SystemClock
import com.kreativekoala.lullabyhaven.player.PlayerManager
import com.kreativekoala.ratingkit.RatingKit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Pure timer maths, unit tested. */
object SleepTimerMath {
    const val MAX_FADE_MS = 60_000L

    /** Fade window: up to 60 s, but never more than a third of the whole timer. */
    fun fadeWindowMs(totalMs: Long): Long = minOf(MAX_FADE_MS, totalMs / 3).coerceAtLeast(0L)

    /**
     * Master gain 0..1. Full volume until the fade window starts, then a squared ramp to silence
     * (squared tracks perceived loudness better than linear).
     */
    fun gain(remainingMs: Long, fadeMs: Long): Float {
        if (fadeMs <= 0L || remainingMs >= fadeMs) return if (remainingMs <= 0L) 0f else 1f
        if (remainingMs <= 0L) return 0f
        val x = remainingMs.toFloat() / fadeMs.toFloat()
        return x * x
    }

    /**
     * Remaining time for the playback notification, rounded up to whole minutes so the
     * notification changes at most once a minute. Null when the timer is off.
     */
    fun notificationRemainingMs(state: SleepTimerState): Long? {
        if (!state.active) return null
        val minutes = (state.remainingMs.coerceAtLeast(0L) + 59_999L) / 60_000L
        return minutes * 60_000L
    }
}

data class SleepTimerState(
    val active: Boolean = false,
    val totalMs: Long = 0L,
    val remainingMs: Long = 0L
) {
    val fraction: Float get() = if (totalMs > 0) remainingMs.toFloat() / totalMs else 0f
}

/**
 * One sleep timer shared by sounds and stories. It fades both players out, then stops them.
 * Uses the monotonic clock so the countdown stays correct while the screen is off.
 */
@Singleton
class SleepTimer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val mixer: SoundMixer,
    private val player: PlayerManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null

    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    fun start(durationMs: Long) {
        cancel()
        com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track("timer_started")
        val total = durationMs.coerceAtLeast(1_000L)
        val fade = SleepTimerMath.fadeWindowMs(total)
        val endAt = SystemClock.elapsedRealtime() + total
        _state.value = SleepTimerState(true, total, total)
        job = scope.launch {
            while (true) {
                val remaining = (endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _state.value = SleepTimerState(true, total, remaining)
                val g = SleepTimerMath.gain(remaining, fade)
                mixer.setMasterGain(g)
                player.setMasterGain(g)
                if (remaining <= 0L) break
                delay(250)
            }
            // The timer faded something out as asked: a completed session. (A story that already ended was counted there.)
            if (mixer.state.value.isPlaying || player.state.value.isPlaying) {
                com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track("timer_finished")
                com.kreativekoala.lullabyhaven.rating.NightSuccess.record(context)
                com.kreativekoala.lullabyhaven.EnjoyPrompt.recordSuccess(context, "timer_finished")
                com.kreativekoala.lullabyhaven.feedback.Trail.ok(com.kreativekoala.lullabyhaven.feedback.Trail.SLEEP_TIMER, total)
                recordForBedtime(total)
            }
            mixer.stop()
            player.pause()
            mixer.setMasterGain(1f)
            player.setMasterGain(1f)
            _state.value = SleepTimerState()
        }
    }

    /** Bedtime reminder: remember what played (story or sounds), the timer length and when the session started. */
    private fun recordForBedtime(totalMs: Long) {
        try {
            val minutes = ((totalMs + 30_000L) / 60_000L).toInt().coerceAtLeast(1)
            val storyId = player.state.value.currentStoryId
            val session = if (player.state.value.isPlaying && storyId != null) {
                com.kreativekoala.lullabyhaven.bedtime.LastSession(
                    com.kreativekoala.lullabyhaven.bedtime.LastSession.STORY, storyId,
                    player.player.mediaMetadata.title?.toString().orEmpty(), minutes,
                )
            } else {
                val kinds = mixer.state.value.activeKinds
                if (kinds.isEmpty()) return
                com.kreativekoala.lullabyhaven.bedtime.LastSession(
                    com.kreativekoala.lullabyhaven.bedtime.LastSession.SOUNDS, kinds.joinToString(",") { it.name }, "", minutes,
                )
            }
            val startCal = java.util.Calendar.getInstance().apply { timeInMillis = System.currentTimeMillis() - totalMs }
            com.kreativekoala.lullabyhaven.bedtime.BedtimeReminder.onTimerFinished(
                context, session, com.kreativekoala.lullabyhaven.bedtime.BedtimeReminder.minuteOfDay(startCal),
            )
        } catch (_: Throwable) {
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        if (_state.value.active) {
            mixer.setMasterGain(1f)
            player.setMasterGain(1f)
        }
        _state.value = SleepTimerState()
    }
}
