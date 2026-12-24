package com.kreativekoala.lullabyhaven.rating

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightSuccessTest {
    private val day = 24L * 60 * 60 * 1000
    private val night = 1_000_000_000_000L

    @Test fun nightSessionIsHandedOverAtTheFirstDaytimeOpen() {
        assertEquals(1, NightSuccess.toReplay(night + 9 * 60 * 60 * 1000L, night, 1, hourOfDay = 8))
    }

    @Test fun nothingIsHandedOverAtNight() {
        for (h in (19..23) + (0..6)) assertEquals("hour $h", 0, NightSuccess.toReplay(night + 1000, night, 2, h))
    }

    @Test fun keptForSevenDaysThenDropped() {
        assertEquals(2, NightSuccess.toReplay(night + 7 * day, night, 2, 12))
        assertEquals(0, NightSuccess.toReplay(night + 7 * day + 1, night, 2, 12))
        assertTrue(NightSuccess.expired(night + 8 * day, night))
        assertFalse(NightSuccess.expired(night + day, night))
        assertTrue(NightSuccess.expired(night - 1, night)) // clock went backwards
    }

    @Test fun atMostThreeAreHandedOver() {
        assertEquals(NightSuccess.MAX_REPLAY, NightSuccess.toReplay(night + day, night, 9, 10))
        assertEquals(0, NightSuccess.toReplay(night + day, 0L, 3, 10))
    }

    @Test fun reviewScheduleIsTheFirstMomentFromDayZero() {
        assertEquals(1, ReviewTiming.CONFIG.minMoments)
        assertEquals(0, ReviewTiming.CONFIG.minDaysSinceFirstOpen)
    }
}
