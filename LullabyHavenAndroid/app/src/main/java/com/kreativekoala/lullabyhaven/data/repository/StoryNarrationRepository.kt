package com.kreativekoala.lullabyhaven.data.repository

import android.content.Context
import android.util.Log
import com.kreativekoala.lullabyhaven.data.NarrationBackoffException
import com.kreativekoala.lullabyhaven.data.NarrationLimitException
import com.kreativekoala.lullabyhaven.data.NarrationQuota
import com.kreativekoala.lullabyhaven.data.api.VoiceApi
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fetches narrated story audio from the shared listenai-backend's synchronous TTS endpoint
 * (POST /api/tts, Kokoro self-hosted synthesis) and caches it on disk so ExoPlayer can play a
 * plain file:// URI.
 *
 * This is the standard-preset-voice narration path (see [BedtimeStory]/[StoryPlayerViewModel]).
 * Cloned-voice narration (a parent's own recorded voice) is a separate, still-unwired flow --
 * see LullabyGeneratorScreen and VoiceApi.createClonedTtsJob.
 */
@Singleton
class StoryNarrationRepository @Inject constructor(
    private val api: VoiceApi,
    private val quota: NarrationQuota,
    @ApplicationContext private val context: Context
) {
    /** Default Kokoro voice: "Bella" (af_bella) -- calm & soothing, a good bedtime-story fit. */
    private val defaultVoiceId = "af_bella"

    /** filesDir (not cacheDir) so the system cannot purge narration; keeps stories playable offline. */
    private fun narrationDir() = File(context.filesDir, "narration").apply { mkdirs() }

    suspend fun narrationFor(storyId: String, text: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cacheFile = File(narrationDir(), "narration_${storyId}_$defaultVoiceId.mp3")
            if (cacheFile.exists() && cacheFile.length() > 0) {
                return@runCatching cacheFile
            }

            // Only a real synthesis counts: the file above is the cache. The gateway enforces its own per-install quota.
            when (val decision = quota.tryAcquire()) {
                is NarrationQuota.Decision.BackedOff -> throw NarrationBackoffException(decision.untilMs)
                is NarrationQuota.Decision.DailyLimit -> throw NarrationLimitException(decision.resetAtMs)
                is NarrationQuota.Decision.Allowed ->
                    if (decision.overLimit) Log.w(TAG, "narration daily limit (${quota.dailyLimit}) exceeded; not enforced yet")
            }

            val response = api.synthesizeStoryAudio(
                requestKey = "$storyId:$defaultVoiceId",
                request = mapOf(
                    "text" to text,
                    "voice_id" to defaultVoiceId,
                    "provider" to "selfhosted"
                )
            )

            if (!response.isSuccessful) {
                if (response.code() == 429 || response.code() == 503) {
                    quota.recordServerRefusal(response.headers()["Retry-After"]?.trim()?.toLongOrNull())
                }
                val errorBody = response.errorBody()?.string().orEmpty()
                error("TTS request failed: HTTP ${response.code()} $errorBody")
            }

            val body = response.body() ?: error("TTS response had no audio body")

            // Write to a side file and rename when complete: a download cut off half way must never become the cached
            // narration, or every later Play would load the damaged file and nothing would ever play.
            val part = File(cacheFile.parentFile, cacheFile.name + ".part")
            try {
                body.byteStream().use { input ->
                    part.outputStream().use { output -> input.copyTo(output) }
                }
                if (part.length() == 0L) error("TTS response was empty")
                if (!part.renameTo(cacheFile)) error("Could not save narration")
            } finally {
                part.delete()
            }

            cacheFile
        }
    }

    /** Deletes the cached narration for [storyId] (it could not be played), so the next try downloads it again. */
    fun discard(storyId: String) {
        File(narrationDir(), "narration_${storyId}_$defaultVoiceId.mp3").delete()
    }

    private companion object {
        const val TAG = "StoryNarration"
    }
}
