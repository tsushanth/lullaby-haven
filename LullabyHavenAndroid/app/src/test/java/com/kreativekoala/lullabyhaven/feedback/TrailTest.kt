package com.kreativekoala.lullabyhaven.feedback

import com.kreativekoala.enjoy.SessionTrail
import com.kreativekoala.lullabyhaven.ui.stories.NarrationFailure
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A plain "Enjoying Lullaby Haven?" No (no reasons) used to arrive with placement only: the app never set a context provider,
 * so nothing said what the person had just done (same gap as SurfSense h-db7886b2b1). These check the trail is wired and says it.
 */
class TrailTest {
    private val records = mutableListOf<List<Any?>>()
    private val original = Trail.sink

    @Before fun capture() { Trail.sink = { a, o, d, c -> records += listOf(a, o, d, c) } }
    @After fun restore() { Trail.sink = original }

    @Test fun narrationFailuresBecomeShortCodes() {
        assertEquals("offline", Trail.code(NarrationFailure.OFFLINE))
        assertEquals("daily_limit", Trail.code(NarrationFailure.DAILY_LIMIT))
        Trail.failed(Trail.STORY_LOAD, 1500, Trail.code(NarrationFailure.BUSY))
        assertEquals(listOf(Trail.STORY_LOAD, SessionTrail.FAILED, 1500L, "busy"), records.single())
    }

    @Test fun codesAreSanitized() {
        Trail.failed(Trail.STORY_PLAY, -5, "playback 2001 user@example.com")
        assertEquals(listOf(Trail.STORY_PLAY, SessionTrail.FAILED, 0L, "playback_2001_user_example.com"), records.single())
        assertEquals("error", Trail.sanitize(""))
        assertTrue(Trail.sanitize("x".repeat(100)).length <= 40)
    }

    @Test fun voiceOutcome() {
        Trail.voice(50_000, 5_000); Trail.voice(50_000, 500); Trail.voice(null, 5_000)
        assertEquals(listOf(SessionTrail.OK, SessionTrail.FAILED, SessionTrail.FAILED), records.map { it[1] })
        assertEquals(listOf(null, "too_short", "too_short"), records.map { it[3] })
    }

    @Test fun recordsReachSessionTrailSnapshot() {
        Trail.sink = original
        Trail.failed(Trail.STORY_LOAD, 2500, "offline")
        val snap = SessionTrail.snapshot()
        assertEquals(Trail.STORY_LOAD, snap["last_action"])
        assertEquals(SessionTrail.FAILED, snap["last_outcome"])
        assertEquals("offline", snap["last_error_code"])
    }

    /** The trail rides on Yes / No only if the app hands it to Enjoy, and only if the main actions record into it. */
    @Test fun wiredIntoTheAppAndEveryMainAction() {
        val src = File("src/main/java/com/kreativekoala/lullabyhaven")
        val enjoy = File(src, "EnjoyPrompt.kt").readText()
        assertTrue(enjoy.contains("com.kreativekoala.enjoy.SessionTrail.init(app)"))
        assertTrue(enjoy.contains("Enjoy.setContextProvider { com.kreativekoala.enjoy.SessionTrail.snapshot() }"))
        assertTrue(enjoy.indexOf("Enjoy.setContextProvider") > enjoy.indexOf("Enjoy.init("))
        val expect = mapOf(
            "ui/stories/StoriesViewModel.kt" to listOf("Trail.ok(Trail.STORY_LOAD", "Trail.failed(Trail.STORY_LOAD, android.os.SystemClock"),
            "player/PlayerManager.kt" to listOf("Trail.STORY_PLAY, player.duration", "\"playback_\${error.errorCode}\""),
            "audio/SleepTimer.kt" to listOf("Trail.SLEEP_TIMER, total)"),
            "ui/myvoice/VoiceRecordingScreen.kt" to listOf("Trail.voice(file?.length()", "Trail.VOICE_RECORD, 0, \"mic_start\""),
        )
        for ((file, needles) in expect) {
            val t = File(src, file).readText()
            for (n in needles) assertTrue("$file: $n", t.contains(n))
        }
    }
}
