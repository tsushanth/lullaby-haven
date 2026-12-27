package com.kreativekoala.lullabyhaven.feedback

/**
 * Failure counts (owner 2026-12-26): outcome names so a broken feature looks different from an unused one. Pure (unit tested);
 * callers pass the name to [FeatureEvents.track], which sends `fe_<name>` daily counts. Fixed codes only: no story, file or
 * error text.
 */
object FeatureOutcomes {
    const val STORY_LOAD_FAILED = "story_load_failed"
    const val VOICE_RECORDED = "voice_recorded"
    const val VOICE_RECORD_FAIL = "voice_record_fail"

    /** Shorter than this is not a usable voice sample. */
    const val MIN_VOICE_MS = 2_000L

    /** A finished recording: a non-empty file at least [MIN_VOICE_MS] long counts as recorded, anything else as failed. */
    fun voiceRecording(fileBytes: Long?, durationMs: Long): String =
        if (fileBytes != null && fileBytes > 0 && durationMs >= MIN_VOICE_MS) VOICE_RECORDED else VOICE_RECORD_FAIL
}
