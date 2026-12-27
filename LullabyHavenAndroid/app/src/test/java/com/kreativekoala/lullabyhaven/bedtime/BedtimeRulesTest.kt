package com.kreativekoala.lullabyhaven.bedtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BedtimeRulesTest {
    private fun post(
        enabled: Boolean = true,
        permitted: Boolean = true,
        now: Int = 19 * 60 + 45,
        bedtime: Int = 20 * 60,
        today: String = "2026-12-25",
        last: String? = "2026-12-24",
        playing: Boolean = false,
        hasSession: Boolean = true,
    ) = BedtimeRules.shouldPost(enabled, permitted, now, bedtime, today, last, playing, hasSession)

    @Test fun postsFifteenMinutesBeforeBedtime() = assertTrue(post())

    @Test fun lateAlarmWithinGraceStillPosts() {
        assertTrue(post(now = 19 * 60 + 45 + 45))
        assertFalse(post(now = 19 * 60 + 45 + 46))
    }

    @Test fun earlyDoesNotPost() = assertFalse(post(now = 19 * 60 + 30))

    @Test fun oncePerDay() = assertFalse(post(last = "2026-12-25"))

    @Test fun notWhilePlayingOffOrWithoutPermission() {
        assertFalse(post(playing = true))
        assertFalse(post(enabled = false))
        assertFalse(post(permitted = false))
        assertFalse(post(hasSession = false))
    }

    @Test fun bedtimeJustAfterMidnightWraps() {
        // Bedtime 00:10 -> notice 23:55 the evening before.
        assertEquals(23 * 60 + 55, BedtimeRules.noticeMinute(10))
        assertTrue(post(now = 23 * 60 + 56, bedtime = 10))
        assertTrue(post(now = 5, bedtime = 10))
    }

    @Test fun minutesUntilWraps() {
        assertEquals(15, BedtimeRules.minutesUntil(19 * 60 + 30, 19 * 60 + 45))
        assertEquals(24 * 60 - 15, BedtimeRules.minutesUntil(20 * 60, 19 * 60 + 45))
    }

    @Test fun usualStartIsEveningCentredMedian() {
        assertNull(BedtimeRules.usualStart(emptyList()))
        assertEquals(20 * 60, BedtimeRules.usualStart(listOf(19 * 60, 20 * 60, 21 * 60)))
        // 23:30, 23:45, 00:30 -> 23:45 (not noon)
        assertEquals(23 * 60 + 45, BedtimeRules.usualStart(listOf(23 * 60 + 30, 30, 23 * 60 + 45)))
        assertEquals(15, BedtimeRules.usualStart(listOf(23 * 60 + 50, 15, 40)))
    }

    @Test fun roundsToFiveMinutes() {
        assertEquals(20 * 60 + 5, BedtimeRules.roundTo5(20 * 60 + 4))
        assertEquals(20 * 60, BedtimeRules.roundTo5(20 * 60 + 2))
        assertEquals(0, BedtimeRules.roundTo5(24 * 60 - 1))
    }

    @Test fun offerOnlyAfterAFinishedTimerAndOnce() {
        assertTrue(BedtimeRules.shouldOffer(timerFinishedOnce = true, offerDone = false, enabled = false))
        assertFalse(BedtimeRules.shouldOffer(timerFinishedOnce = false, offerDone = false, enabled = false))
        assertFalse(BedtimeRules.shouldOffer(timerFinishedOnce = true, offerDone = true, enabled = false))
        assertFalse(BedtimeRules.shouldOffer(timerFinishedOnce = true, offerDone = false, enabled = true))
    }

    @Test fun startsKeepTheNewest() {
        val many = (1..20).fold(emptyList<Int>()) { acc, m -> BedtimeRules.appendStart(acc, m) }
        assertEquals(BedtimeRules.MAX_STARTS, many.size)
        assertEquals(20, many.last())
    }

    @Test fun lastSessionRoundTrips() {
        val s = LastSession(LastSession.STORY, "moon-1", "The Sleepy Moon", 30)
        assertEquals(s, LastSession.decode(s.encode()))
        val sounds = LastSession(LastSession.SOUNDS, "RAIN,FAN", "", 45)
        assertEquals(sounds, LastSession.decode(sounds.encode()))
        assertNull(LastSession.decode("garbage"))
        assertNull(LastSession.decode(null))
    }

    @Test fun eventTriggersFitTheServer() {
        val all = listOf(
            NotifEvents.triggerShown(BedtimeReminder.KIND), NotifEvents.triggerOpened(BedtimeReminder.KIND),
            NotifEvents.triggerPermission(true, "offer"), NotifEvents.triggerPermission(false, "settings"),
            NotifEvents.triggerSetting(true), NotifEvents.triggerSetting(false),
        )
        all.forEach { assertTrue(it, Regex("^[A-Za-z0-9][A-Za-z0-9_.-]{0,47}$").matches("$it.robot_maybe")) }
        assertEquals("notif_permission_granted_other", NotifEvents.triggerPermission(true, "x"))
    }
}
