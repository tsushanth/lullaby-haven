package com.kreativekoala.lullabyhaven.rating

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewTimingTest {
    private fun at(hour: Int, story: Boolean = false, sounds: Boolean = false, timer: Boolean = false) =
        ReviewTiming.mayAsk(hour, story, sounds, timer)

    @Test fun allowedInTheDaytimeWhenQuiet() {
        for (h in 7..18) assertTrue("hour $h", at(h))
    }

    @Test fun neverAtBedtimeOrDuringTheNight() {
        for (h in (19..23) + (0..6)) assertFalse("hour $h", at(h))
    }

    @Test fun neverWhileAnythingIsPlayingOrTimed() {
        assertFalse(at(12, story = true))
        assertFalse(at(12, sounds = true))
        assertFalse(at(12, timer = true))
    }
}
