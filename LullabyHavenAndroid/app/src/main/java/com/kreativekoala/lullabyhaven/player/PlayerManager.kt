package com.kreativekoala.lullabyhaven.player

import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.kreativekoala.ratingkit.RatingKit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class PlaybackState(
    val isPlaying: Boolean = false,
    val currentStoryId: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    /** The story's audio could not be played (for example a damaged file). Play would do nothing until it is loaded again. */
    val failedStoryId: String? = null
)

/**
 * ExoPlayer-backed playback controller for narrated stories. It owns the single player
 * instance; [PlaybackService] only wraps it in a MediaSession and must never release it.
 *
 * Audio focus and "becoming noisy" (headphones unplugged) are handled by ExoPlayer itself.
 * Calling [play] also connects a MediaController to [PlaybackService], which binds the service
 * so Media3 can promote it to the foreground with a lock-screen / notification player.
 */
@Singleton
class PlayerManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build(),
            /* handleAudioFocus = */ true
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_LOCAL)
        .build()

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var masterGain = 1f

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            _state.value = _state.value.copy(
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L)
            )
            if (player.isPlaying) handler.postDelayed(this, 500)
        }
    }

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
                handler.removeCallbacks(ticker)
                if (isPlaying) handler.post(ticker)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                // A story heard to the end. Usually the screen is off, so only remember it; Tonight asks later (a night
                // session is kept until the first daytime open, see NightSuccess).
                if (playbackState == Player.STATE_ENDED) {
                    com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track("story_finished")
                    com.kreativekoala.lullabyhaven.rating.NightSuccess.record(context)
                    com.kreativekoala.lullabyhaven.EnjoyPrompt.recordSuccess(context, "story_finished")
                    com.kreativekoala.lullabyhaven.feedback.Trail.ok(com.kreativekoala.lullabyhaven.feedback.Trail.STORY_PLAY, player.duration.coerceAtLeast(0L))
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                // Forget the item so the next play() prepares it again, and tell the screen.
                com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track("story_play_error")
                com.kreativekoala.lullabyhaven.feedback.Trail.failed(
                    com.kreativekoala.lullabyhaven.feedback.Trail.STORY_PLAY, player.currentPosition.coerceAtLeast(0L), "playback_${error.errorCode}"
                )
                val id = _state.value.currentStoryId
                _state.value = _state.value.copy(isPlaying = false, currentStoryId = null, failedStoryId = id)
            }

            override fun onEvents(p: Player, events: Player.Events) {
                _state.value = _state.value.copy(
                    positionMs = p.currentPosition.coerceAtLeast(0L),
                    durationMs = p.duration.coerceAtLeast(0L)
                )
            }
        })
    }

    private fun connectToService() {
        if (controller != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            controller = runCatching { future.get() }.getOrNull()
        }, MoreExecutors.directExecutor())
    }

    fun play(storyId: String, uri: String, title: String? = null) {
        connectToService()
        if (_state.value.failedStoryId != null) _state.value = _state.value.copy(failedStoryId = null)
        if (_state.value.currentStoryId != storyId) {
            // Feature counter: a story was started (no story id or title is sent).
            com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track("story_played")
            val item = MediaItem.Builder()
                .setUri(uri)
                .setMediaMetadata(
                    MediaMetadata.Builder().setTitle(title).setArtist("Lullaby Haven").build()
                )
                .build()
            player.setMediaItem(item)
            player.prepare()
            _state.value = _state.value.copy(currentStoryId = storyId)
        }
        resume()
    }

    fun pause() = player.pause()

    fun togglePlayPause() {
        if (player.isPlaying) player.pause() else resume()
    }

    /** Play from where it is; a story heard to the end starts again from the top (ExoPlayer ignores play() once ended). */
    private fun resume() {
        if (needsRewind(player.playbackState)) player.seekTo(0L)
        player.play()
    }

    companion object {
        /** True when Play must rewind first: the story already played to the end, so play() alone would do nothing. */
        fun needsRewind(playbackState: Int): Boolean = playbackState == Player.STATE_ENDED
    }

    fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    /** Master gain 0..1 used by the sleep timer fade-out. */
    fun setMasterGain(gain: Float) {
        masterGain = gain.coerceIn(0f, 1f)
        player.volume = masterGain
    }

    fun stop() {
        player.stop()
        player.clearMediaItems()
        player.volume = 1f
        _state.value = PlaybackState()
    }
}
