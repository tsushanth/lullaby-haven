package com.kreativekoala.lullabyhaven.feedback

import com.kreativekoala.enjoy.SessionTrail

/**
 * Lullaby Haven's glue for RatingKit-Android's [SessionTrail]: what the person just did rides on an "Enjoying Lullaby Haven?"
 * Yes / No (via `Enjoy.setContextProvider` in EnjoyPrompt.init). Without it a plain No arrives with placement only and says
 * nothing about what went wrong (same gap as SurfSense fix harness h-db7886b2b1).
 *
 * Action ids, outcomes, short fixed codes and timings only: never a story id or title, audio, a file name or an exception
 * message. Memory only, like [SessionTrail.record].
 */
object Trail {
    /** Narration for a story fetched (or read from cache) so it can play. Codes: NarrationFailure names, lowercased. */
    const val STORY_LOAD = "story_load"
    /** A story played to the end, or the player failed (`playback_<media3 error code>`). */
    const val STORY_PLAY = "story_play"
    /** A sleep timer that ran out and faded the sound out. */
    const val SLEEP_TIMER = "sleep_timer"
    /** A voice sample recorded on My Voice. Codes: `too_short`, `mic_start`. */
    const val VOICE_RECORD = "voice_record"

    private val CODE_CHARS = Regex("[^A-Za-z0-9_.:-]")

    /** Where records go. Tests swap it; the app always uses [SessionTrail.record]. */
    @Volatile internal var sink: (action: String, outcome: String, durationMs: Long, code: String?) -> Unit =
        { a, o, d, c -> SessionTrail.record(a, o, d, c) }

    internal fun sanitize(raw: String): String = raw.replace(CODE_CHARS, "_").take(40).ifEmpty { "error" }

    fun ok(action: String, durationMs: Long) = record(action, SessionTrail.OK, durationMs, null)

    fun failed(action: String, durationMs: Long, code: String) = record(action, SessionTrail.FAILED, durationMs, sanitize(code))

    fun cancelled(action: String, durationMs: Long) = record(action, SessionTrail.CANCELLED, durationMs, null)

    /** A narration failure as a code: the enum name, lowercased (`offline`, `daily_limit`, `busy`, ...). */
    fun code(failure: Enum<*>): String = failure.name.lowercase()

    /** A finished voice recording, judged the same way as [FeatureOutcomes.voiceRecording]. */
    fun voice(fileBytes: Long?, durationMs: Long) =
        if (FeatureOutcomes.voiceRecording(fileBytes, durationMs) == FeatureOutcomes.VOICE_RECORDED) ok(VOICE_RECORD, durationMs)
        else failed(VOICE_RECORD, durationMs, "too_short")

    private fun record(action: String, outcome: String, durationMs: Long, code: String?) {
        try { sink(action, outcome, durationMs.coerceAtLeast(0L), code) } catch (_: Throwable) {}
    }
}
