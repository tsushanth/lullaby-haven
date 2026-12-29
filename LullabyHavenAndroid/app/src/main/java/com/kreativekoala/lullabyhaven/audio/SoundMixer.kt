package com.kreativekoala.lullabyhaven.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.core.content.ContextCompat
import com.kreativekoala.lullabyhaven.player.SoundService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** Pure mixer model (unit tested). Levels are 0..1; absent or 0 means the layer is off. */
data class MixerState(
    val levels: Map<SoundKind, Float> = emptyMap(),
    val paused: Boolean = true,
    val masterGain: Float = 1f
) {
    val activeKinds: Set<SoundKind> get() = levels.filterValues { it > 0f }.keys
    val isPlaying: Boolean get() = !paused && activeKinds.isNotEmpty()

    fun withLevel(kind: SoundKind, level: Float): MixerState {
        val clamped = level.coerceIn(0f, 1f)
        val next = if (clamped <= 0f) levels - kind else levels + (kind to clamped)
        return copy(levels = next)
    }

    /** Effective per-layer volume after master gain and ducking. */
    fun effective(kind: SoundKind, duck: Float = 1f): Float =
        ((levels[kind] ?: 0f) * masterGain * duck).coerceIn(0f, 1f)
}

/**
 * Mixes several looping synthesized layers with independent volumes. Playback is kept alive by
 * [SoundService] (foreground, mediaPlayback). Takes audio focus, and stops when another app or
 * the story narrator takes it.
 */
@Singleton
class SoundMixer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val tracks = mutableMapOf<SoundKind, AudioTrack>()
    private val buffers = ConcurrentHashMap<SoundKind, ShortArray>()
    private var focusRequest: AudioFocusRequest? = null
    private var duck = 1f

    /**
     * A message for the person when Play could not start sounds (another app holds audio, for example a call, or the
     * phone refused to open an audio track). Collected by the Tonight and Sounds screens.
     */
    private val _notices = kotlinx.coroutines.flow.MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val notices: kotlinx.coroutines.flow.SharedFlow<Int> = _notices

    private val mixStore: MixStore = PrefsMixStore(context)

    // Restore last night's layers paused: nothing plays (and no foreground service starts) until Play.
    private val _state = MutableStateFlow(
        MixerState(levels = runCatching { mixStore.load() }.getOrDefault(emptyMap()), paused = true)
    )
    val state: StateFlow<MixerState> = _state.asStateFlow()

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> stop()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pauseTracks()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> { duck = 0.3f; applyVolumes() }
            AudioManager.AUDIOFOCUS_GAIN -> { duck = 1f; applyVolumes(); if (_state.value.isPlaying) playTracks() }
        }
    }

    @Synchronized
    fun setLevel(kind: SoundKind, level: Float) {
        _state.value = _state.value.withLevel(kind, level)
        runCatching { mixStore.save(_state.value.levels) }
        if (level <= 0f) {
            tracks.remove(kind)?.let { runCatching { it.stop() }; it.release() }
            if (_state.value.activeKinds.isEmpty()) stop()
            return
        }
        if (_state.value.paused) start()
        scope.launch { prepareTrackOrSay(kind) }
        applyVolumes()
    }

    @Synchronized
    fun start() {
        if (_state.value.activeKinds.isEmpty()) return
        if (!requestFocus()) {
            // Play would otherwise do nothing at all: say why.
            com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track("mix_focus_denied")
            _notices.tryEmit(com.kreativekoala.lullabyhaven.R.string.sounds_audio_busy)
            return
        }
        // Feature counter: a sound mix starts playing (from paused only; level changes while playing are not counted).
        if (_state.value.paused) com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track("mix_started")
        _state.value = _state.value.copy(paused = false)
        ContextCompat.startForegroundService(context, Intent(context, SoundService::class.java))
        scope.launch { _state.value.activeKinds.forEach { prepareTrackOrSay(it) } }
        playTracks()
    }

    @Synchronized
    fun stop() {
        pauseTracks()
        _state.value = _state.value.copy(paused = true)
        abandonFocus()
    }

    fun toggle() { if (_state.value.isPlaying) stop() else start() }

    @Synchronized
    fun setMasterGain(gain: Float) {
        _state.value = _state.value.copy(masterGain = gain.coerceIn(0f, 1f))
        applyVolumes()
    }

    /**
     * Renders the PCM loop for [kind] WITHOUT holding the mixer lock, then attaches the track.
     *
     * Invariant: SoundSynth.render must never run inside a @Synchronized method. Rendering can take
     * seconds (up to 24 s of audio), and setLevel/setMasterGain are called on the main thread, so
     * holding the lock while rendering would freeze the UI. Two concurrent renders of the same kind
     * are possible but harmless: the first result stored wins.
     */
    /** [prepareTrack], but a track the phone refuses to open is said, not a crash or a silent layer. */
    private fun prepareTrackOrSay(kind: SoundKind) {
        try {
            prepareTrack(kind)
        } catch (e: Exception) {
            com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track("mix_track_failed")
            _notices.tryEmit(com.kreativekoala.lullabyhaven.R.string.sounds_start_failed)
        }
    }

    private fun prepareTrack(kind: SoundKind) {
        if (kind !in _state.value.activeKinds) return
        val pcm = buffers[kind] ?: SoundSynth.render(kind).let { buffers.putIfAbsent(kind, it) ?: it }
        ensureTrack(kind, pcm)
    }

    @Synchronized
    private fun ensureTrack(kind: SoundKind, pcm: ShortArray) {
        // Re-check under the lock: the layer may have been turned off while it was rendering.
        if (tracks.containsKey(kind) || kind !in _state.value.activeKinds) return
        val bytes = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SoundSynth.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.setLoopPoints(0, pcm.size, -1)
        track.setVolume(_state.value.effective(kind, duck))
        tracks[kind] = track
        if (_state.value.isPlaying) track.play()
    }

    @Synchronized
    private fun playTracks() { tracks.values.forEach { runCatching { it.play() } } }

    @Synchronized
    private fun pauseTracks() { tracks.values.forEach { runCatching { it.pause() } } }

    @Synchronized
    private fun applyVolumes() {
        val s = _state.value
        tracks.forEach { (kind, t) -> t.setVolume(s.effective(kind, duck)) }
    }

    private fun requestFocus(): Boolean {
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setOnAudioFocusChangeListener(focusListener)
            .build()
        focusRequest = req
        return audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
    }
}
