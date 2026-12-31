package com.kreativekoala.lullabyhaven.ui

import com.kreativekoala.lullabyhaven.R
import com.kreativekoala.lullabyhaven.data.NarrationBackoffException
import com.kreativekoala.lullabyhaven.data.NarrationLimitException
import com.kreativekoala.lullabyhaven.data.NarrationQuota
import com.kreativekoala.lullabyhaven.data.QuotaStore
import com.kreativekoala.lullabyhaven.ui.stories.NarrationFailure
import com.kreativekoala.lullabyhaven.ui.stories.narrationFailureOf
import com.kreativekoala.lullabyhaven.ui.stories.narrationFailureText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** A failed narration always says what happened and what to do next (unresponsive-tap audit, 2026-12-29). */
class NarrationFailureTest {

    @Test fun offlineSaysCheckTheConnection() {
        for (e in listOf(UnknownHostException("x"), java.net.ConnectException(), IOException("reset"))) {
            assertEquals(NarrationFailure.OFFLINE, narrationFailureOf(e))
        }
        assertEquals(R.string.narration_offline, narrationFailureText(NarrationFailure.OFFLINE))
    }

    /** A read timeout is a slow (cold) voice server, not a lost connection: "busy, try again", not "check your internet". */
    @Test fun aTimeoutSaysBusyNotOffline() {
        assertEquals(NarrationFailure.BUSY, narrationFailureOf(SocketTimeoutException("timeout")))
    }

    /**
     * S22 12-30: the first online narration sat ~55 s on "Preparing narration..." with nothing to tap. The loading state
     * now explains the wait after a few seconds and always has Cancel; Cancel ends in a state with Try again.
     */
    @Test fun preparingNarrationExplainsTheWaitAndCanBeCancelled() {
        val screen = src("ui/stories/StoryPlayerScreen.kt")
        val loading = screen.substringAfter("NarrationStatus.LOADING ->").substringBefore("NarrationStatus.FAILED ->")
        // The stateless StoryPlayerContent takes onCancelNarration; StoryPlayerScreen wires it to the view model.
        assertTrue(loading.contains("onClick = onCancelNarration"))
        assertTrue(screen.contains("onCancelNarration = viewModel::cancelNarration"))
        assertTrue(loading.contains("R.string.action_cancel"))
        assertTrue(loading.contains("delay(NARRATION_SLOW_AFTER_MS)") && loading.contains("R.string.narration_slow"))
        assertTrue(com.kreativekoala.lullabyhaven.ui.stories.NARRATION_SLOW_AFTER_MS in 3_000L..10_000L)
        assertEquals(R.string.narration_cancelled, narrationFailureText(NarrationFailure.CANCELLED))

        val vm = src("ui/stories/StoriesViewModel.kt")
        val cancel = vm.substringAfter("fun cancelNarration()").substringBefore("fun togglePlayPause")
        assertTrue(cancel.contains("narrationJob?.cancel()"))
        assertTrue(cancel.contains("NarrationFailure.CANCELLED"))
        assertTrue("a second play must cancel the first download", vm.contains("narrationJob?.cancel() // a second tap"))
    }

    private fun src(path: String): String {
        val rel = "src/main/java/com/kreativekoala/lullabyhaven/$path"
        return listOf(rel, "app/$rel").map { java.io.File(it) }.first { it.exists() }.readText()
    }

    @Test fun serverRefusalsSayTryLater() {
        assertEquals(NarrationFailure.BUSY, narrationFailureOf(NarrationBackoffException(0)))
        assertEquals(NarrationFailure.BUSY, narrationFailureOf(IllegalStateException("TTS request failed: HTTP 429 slow down")))
        assertEquals(NarrationFailure.BUSY, narrationFailureOf(IllegalStateException("TTS request failed: HTTP 503 ")))
    }

    @Test fun unknownErrorsKeepTheGeneralMessage() {
        assertEquals(NarrationFailure.OTHER, narrationFailureOf(IllegalStateException("TTS request failed: HTTP 500 boom")))
        assertEquals(R.string.narration_unavailable, narrationFailureText(NarrationFailure.OTHER))
    }

    /** Content runs out: today's narrations are used up. The person is told it is a limit, not a network problem. */
    @Test fun usedUpDailyNarrationsSayTryTomorrow() {
        val store = object : QuotaStore {
            val m = mutableMapOf<String, Any>()
            override fun getInt(key: String, default: Int) = (m[key] as Int?) ?: default
            override fun getLong(key: String, default: Long) = (m[key] as Long?) ?: default
            override fun put(values: Map<String, Any>) { m.putAll(values) }
        }
        val quota = NarrationQuota(store, enforce = true, dailyLimit = 2, clock = { 1_000_000L })
        repeat(2) { assertTrue(quota.tryAcquire() is NarrationQuota.Decision.Allowed) }
        val d = quota.tryAcquire() as NarrationQuota.Decision.DailyLimit
        val failure = narrationFailureOf(NarrationLimitException(d.resetAtMs))
        assertEquals(NarrationFailure.DAILY_LIMIT, failure)
        assertEquals(R.string.narration_limit, narrationFailureText(failure))
    }

    @Test fun everyFailureHasItsOwnMessage() {
        val texts = NarrationFailure.values().map { narrationFailureText(it) }
        assertEquals(texts.size, texts.toSet().size)
    }
}
