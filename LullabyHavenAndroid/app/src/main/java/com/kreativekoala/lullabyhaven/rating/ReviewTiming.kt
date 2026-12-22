package com.kreativekoala.lullabyhaven.rating

/**
 * When Lullaby Haven may let Play show its review card: in the daytime and with nothing playing. A story or sleep timer
 * that finishes at night is only remembered (see RatingKit.recordSuccess); the card must never light up a bedroom.
 */
object ReviewTiming {
    /** 2 moments, at least 1 day since the first open, then the library's gaps and 3 lifetime asks. */
    val CONFIG = com.kreativekoala.ratingkit.RatingPolicy.Config(minMoments = 2, minDaysSinceFirstOpen = 1)

    /** Local hours, 07:00 to 18:59. */
    val DAYTIME_HOURS = 7..18

    fun mayAsk(hourOfDay: Int, storyPlaying: Boolean, soundsPlaying: Boolean, timerRunning: Boolean): Boolean =
        hourOfDay in DAYTIME_HOURS && !storyPlaying && !soundsPlaying && !timerRunning
}
