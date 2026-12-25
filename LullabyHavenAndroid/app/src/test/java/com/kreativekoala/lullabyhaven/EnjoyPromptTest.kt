package com.kreativekoala.lullabyhaven

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** "Enjoying <App>?" is offered only from calm-moment code paths, never mid-task, onboarding or paywall. */
class EnjoyPromptTest {
    private val src = File("src/main/java/com/kreativekoala/lullabyhaven")

    @Test fun offeredOnlyFromCalmMoments() {
        val callers = src.walkTopDown().filter { it.extension == "kt" && it.name != "EnjoyPrompt.kt" }
            .filter { it.readText().contains("EnjoyPrompt.maybeShow") }.map { it.name }.toSet()
        assertEquals(setOf("TonightScreen.kt"), callers)
        val forbidden = listOf<String>("PaywallScreen.kt")
        src.walkTopDown().filter { it.name in forbidden }.forEach { assertFalse(it.name, it.readText().contains("Enjoy")) }
    }

    @Test fun placementsAreValidIds() {
        for (p in listOf(EnjoyPrompt.PLACEMENT_TONIGHT)) {
            assertTrue(p, Regex("[a-z0-9_]{1,40}").matches(p))
        }
    }

    /** Every finished session that feeds the review card is also an Enjoy success, including the daytime replay of night ones. */
    @Test fun everySuccessHookAlsoRecordsEnjoy() {
        for (name in listOf("player/PlayerManager.kt", "audio/SleepTimer.kt")) {
            val t = File(src, name).readText()
            val i = t.indexOf("NightSuccess.record(context)")
            assertTrue(name, i > 0)
            assertTrue(name, t.indexOf("EnjoyPrompt.recordSuccess(context, \"", i) in i..(i + 200))
        }
        val main = File(src, "MainActivity.kt").readText()
        assertTrue(main.contains("if (com.kreativekoala.lullabyhaven.rating.NightSuccess.replayIfDaytime(this) > 0) EnjoyPrompt.recordSuccess(this, \"night_session\")"))
    }

    /** Kids app: the No step is reasons-only, so no text box is shown and no typed text is ever sent. */
    @Test fun noStepIsReasonsOnly() {
        val cfg = EnjoyPrompt.config("Lullaby Haven")
        assertFalse(cfg.allowText)
        assertTrue(File(src, "EnjoyPrompt.kt").readText().contains("Enjoy.init(app, config("))
    }

    /** Answers and tapped reasons reach our server (HttpSink, like the other apps); the email option for a reply stays. */
    @Test fun answersGoToTheServerAndReplyEmailStays() {
        val cfg = EnjoyPrompt.config("Lullaby Haven")
        assertTrue(cfg.sink is com.kreativekoala.enjoy.HttpSink)
        assertEquals("support@kreativekoala.llc", cfg.replyEmail)
    }
}
