package com.kreativekoala.lullabyhaven.data

import android.content.Context
import java.util.Calendar
import java.util.TimeZone

/** Minimal key-value storage so the quota can be tested without Android. */
interface QuotaStore {
    fun getInt(key: String, default: Int): Int
    fun getLong(key: String, default: Long): Long
    fun put(values: Map<String, Any>)
}

class PrefsQuotaStore(context: Context) : QuotaStore {
    private val prefs = context.getSharedPreferences("lullaby_haven_narration_quota", Context.MODE_PRIVATE)
    override fun getInt(key: String, default: Int) = prefs.getInt(key, default)
    override fun getLong(key: String, default: Long) = prefs.getLong(key, default)
    override fun put(values: Map<String, Any>) {
        val e = prefs.edit()
        for ((k, v) in values) when (v) {
            is Int -> e.putInt(k, v)
            is Long -> e.putLong(k, v)
        }
        e.apply()
    }
}

/**
 * Per-install limit on how many narrations the app asks the shared TTS gateway to synthesise per local day,
 * plus a back-off after the gateway refuses a request. Cache hits never reach this class.
 *
 * This is a backstop for a well-behaved client. It cannot stop a modified client, which can call the gateway
 * directly: the quota that matters is the gateway's (see docs/tts-quota-contract.md). The gateway's refusals
 * (429 or 503 with Retry-After) are always honoured; the local daily limit only blocks when [enforce] is true,
 * otherwise it is counted and reported.
 */
class NarrationQuota(
    private val store: QuotaStore,
    private val enforce: Boolean,
    val dailyLimit: Int = DEFAULT_DAILY_LIMIT,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val zone: () -> TimeZone = { TimeZone.getDefault() },
) {
    sealed interface Decision {
        /** Go ahead. [overLimit] is true in report mode when enforcement would have refused. */
        data class Allowed(val overLimit: Boolean = false) : Decision
        data class DailyLimit(val resetAtMs: Long) : Decision
        data class BackedOff(val untilMs: Long) : Decision
    }

    /** Called before a network narration. Counts the attempt when it is allowed. */
    @Synchronized
    fun tryAcquire(): Decision {
        val now = clock()
        val until = store.getLong(KEY_BLOCKED_UNTIL, 0L)
        if (until > now) return Decision.BackedOff(until)

        val day = dayKey(now)
        val used = if (store.getInt(KEY_DAY, 0) == day) store.getInt(KEY_USED, 0) else 0
        val over = used >= dailyLimit
        if (over && enforce) return Decision.DailyLimit(nextMidnight(now))
        store.put(mapOf(KEY_DAY to day, KEY_USED to used + 1))
        return Decision.Allowed(overLimit = over)
    }

    /** The gateway said no. Wait [retryAfterSeconds] (clamped to a sane range) before asking again. */
    @Synchronized
    fun recordServerRefusal(retryAfterSeconds: Long?) {
        val seconds = (retryAfterSeconds ?: DEFAULT_BACKOFF_SECONDS).coerceIn(MIN_BACKOFF_SECONDS, MAX_BACKOFF_SECONDS)
        store.put(mapOf(KEY_BLOCKED_UNTIL to clock() + seconds * 1000L))
    }

    private fun cal(ms: Long) = Calendar.getInstance(zone()).apply { timeInMillis = ms }

    private fun dayKey(ms: Long): Int {
        val c = cal(ms)
        return c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
    }

    private fun nextMidnight(ms: Long): Long {
        val c = cal(ms)
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    companion object {
        /** More than the number of stories in the app, so a person narrating everything in one evening is never blocked. */
        const val DEFAULT_DAILY_LIMIT = 10
        const val DEFAULT_BACKOFF_SECONDS = 300L
        const val MIN_BACKOFF_SECONDS = 30L
        const val MAX_BACKOFF_SECONDS = 24 * 3600L
        private const val KEY_DAY = "day"
        private const val KEY_USED = "used"
        private const val KEY_BLOCKED_UNTIL = "blocked_until"
    }
}

class NarrationLimitException(val resetAtMs: Long) : Exception("Narration limit reached for today")
class NarrationBackoffException(val untilMs: Long) : Exception("Narration is paused for a while")
