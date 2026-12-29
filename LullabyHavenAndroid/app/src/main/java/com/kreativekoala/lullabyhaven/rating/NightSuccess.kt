package com.kreativekoala.lullabyhaven.rating

import android.content.Context
import com.kreativekoala.ratingkit.RatingKit
import java.util.Calendar

/**
 * A story or sleep timer that finishes at night is the app's success, but the review card may only show in the quiet
 * daytime ([ReviewTiming]) and RatingKit keeps a remembered success for 48 hours only. Night-only users therefore never
 * reached the card. So a success outside [ReviewTiming.DAYTIME_HOURS] is kept here (up to [KEEP_DAYS] days) and handed to
 * RatingKit at the first daytime open of the app ([replayIfDaytime], from MainActivity.onResume). From then on RatingKit's
 * own 48 hours apply, and Tonight asks as before. A daytime success goes straight to RatingKit.
 *
 * Each finished session still counts as exactly one moment; only the time it is handed over changes.
 */
object NightSuccess {
    const val KEEP_DAYS = 7
    /** At most this many night sessions are handed over at once (they only need to reach minMoments). */
    const val MAX_REPLAY = 3
    private const val DAY_MS = 24L * 60 * 60 * 1000
    private const val PREFS = "review_night_success"
    private const val KEY_FIRST_AT = "first_at"
    private const val KEY_COUNT = "count"

    /** Pure: is this hour in the daytime window in which the card may show? */
    fun isDaytime(hourOfDay: Int): Boolean = hourOfDay in ReviewTiming.DAYTIME_HOURS

    /** Pure: how many kept night sessions to hand over now (0 = none, or they are too old and are dropped). */
    fun toReplay(nowMs: Long, firstAtMs: Long, count: Int, hourOfDay: Int): Int {
        if (firstAtMs <= 0L || count <= 0 || !isDaytime(hourOfDay)) return 0
        if (nowMs < firstAtMs || nowMs - firstAtMs > KEEP_DAYS * DAY_MS) return 0
        return count.coerceAtMost(MAX_REPLAY)
    }

    /** Pure: kept sessions older than [KEEP_DAYS] are dropped. */
    fun expired(nowMs: Long, firstAtMs: Long): Boolean = firstAtMs > 0L && (nowMs < firstAtMs || nowMs - firstAtMs > KEEP_DAYS * DAY_MS)

    /** A story ended or the sleep timer faded out. Safe from any thread. */
    fun record(context: Context) {
        com.kreativekoala.lullabyhaven.feedback.Activation.coreDone()
        if (isDaytime(hourNow())) {
            RatingKit.recordSuccess(context)
            // Daytime only, like the review card: the calm moment for Play's update dialog (next idle Tonight resume).
            com.kreativekoala.update.InAppUpdate.noteCalmMoment()
            return
        }
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        synchronized(this) {
            val now = System.currentTimeMillis()
            val first = p.getLong(KEY_FIRST_AT, 0L).takeUnless { expired(now, it) } ?: 0L
            val n = if (first == 0L) 0 else p.getInt(KEY_COUNT, 0)
            p.edit().putLong(KEY_FIRST_AT, if (first == 0L) now else first).putInt(KEY_COUNT, n + 1).apply()
        }
    }

    /** The app came to the front. In the daytime, hands kept night sessions to RatingKit. Returns how many. */
    fun replayIfDaytime(context: Context): Int {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val n = synchronized(this) {
            val now = System.currentTimeMillis()
            val first = p.getLong(KEY_FIRST_AT, 0L)
            if (expired(now, first)) {
                p.edit().clear().apply()
                return 0
            }
            val n = toReplay(now, first, p.getInt(KEY_COUNT, 0), hourNow())
            if (n > 0) p.edit().clear().apply()
            n
        }
        repeat(n) { RatingKit.recordSuccess(context) }
        if (n > 0) com.kreativekoala.update.InAppUpdate.noteCalmMoment()
        return n
    }

    private fun hourNow(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
}
