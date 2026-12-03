package com.kreativekoala.lullabyhaven.rating

/**
 * When Lullaby Haven may let Play show its review card: in the daytime and with nothing playing. A story or sleep timer
 * that finishes at night is only remembered (see RatingKit.recordSuccess); the card must never light up a bedroom.
 */
object ReviewTiming {
    /** Local hours, 07:00 to 18:59. */
    val DAYTIME_HOURS = 7..18

    fun mayAsk(hourOfDay: Int, storyPlaying: Boolean, soundsPlaying: Boolean, timerRunning: Boolean): Boolean =
        hourOfDay in DAYTIME_HOURS && !storyPlaying && !soundsPlaying && !timerRunning
}
