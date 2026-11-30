package com.kreativekoala.lullabyhaven.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class NarrationQuotaTest {
    private class MemStore : QuotaStore {
        val m = HashMap<String, Any>()
        override fun getInt(key: String, default: Int) = (m[key] as? Int) ?: default
        override fun getLong(key: String, default: Long) = (m[key] as? Long) ?: default
        override fun put(values: Map<String, Any>) { m.putAll(values) }
    }

    private val utc = TimeZone.getTimeZone("UTC")
    private var now = at(2026, Calendar.NOVEMBER, 30, 20, 0)
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int): Long =
        Calendar.getInstance(utc).apply { clear(); set(y, mo, d, h, mi) }.timeInMillis

    private fun quota(store: QuotaStore = MemStore(), enforce: Boolean, limit: Int = 3) =
        NarrationQuota(store, enforce, limit, clock = { now }, zone = { utc })

    @Test fun enforceRefusesAfterTheDailyLimitAndReportsWhenItResets() {
        val q = quota(enforce = true)
        repeat(3) { assertEquals(NarrationQuota.Decision.Allowed(false), q.tryAcquire()) }
        val d = q.tryAcquire()
        assertTrue(d is NarrationQuota.Decision.DailyLimit)
        assertEquals(at(2026, Calendar.DECEMBER, 1, 0, 0), (d as NarrationQuota.Decision.DailyLimit).resetAtMs)
    }

    @Test fun reportModeNeverRefusesButFlagsTheExcess() {
        val q = quota(enforce = false)
        repeat(3) { q.tryAcquire() }
        assertEquals(NarrationQuota.Decision.Allowed(true), q.tryAcquire())
        assertEquals(NarrationQuota.Decision.Allowed(true), q.tryAcquire())
    }

    @Test fun theCountSurvivesARestartAndResetsNextDay() {
        val store = MemStore()
        repeat(3) { quota(store, enforce = true).tryAcquire() }
        assertTrue(quota(store, enforce = true).tryAcquire() is NarrationQuota.Decision.DailyLimit)
        now = at(2026, Calendar.DECEMBER, 1, 0, 1)
        assertEquals(NarrationQuota.Decision.Allowed(false), quota(store, enforce = true).tryAcquire())
    }

    @Test fun aServerRefusalBacksOffInEveryMode() {
        for (enforce in listOf(false, true)) {
            val q = quota(enforce = enforce)
            q.recordServerRefusal(120)
            val d = q.tryAcquire()
            assertEquals(NarrationQuota.Decision.BackedOff(now + 120_000), d)
            now += 121_000
            assertEquals(NarrationQuota.Decision.Allowed(false), q.tryAcquire())
        }
    }

    @Test fun retryAfterIsClamped() {
        val q = quota(enforce = false)
        q.recordServerRefusal(1)
        assertEquals(NarrationQuota.Decision.BackedOff(now + NarrationQuota.MIN_BACKOFF_SECONDS * 1000), q.tryAcquire())
        val q2 = quota(enforce = false)
        q2.recordServerRefusal(10_000_000)
        assertEquals(NarrationQuota.Decision.BackedOff(now + NarrationQuota.MAX_BACKOFF_SECONDS * 1000), q2.tryAcquire())
        val q3 = quota(enforce = false)
        q3.recordServerRefusal(null)
        assertEquals(NarrationQuota.Decision.BackedOff(now + NarrationQuota.DEFAULT_BACKOFF_SECONDS * 1000), q3.tryAcquire())
    }

    @Test fun aBackedOffAttemptIsNotCounted() {
        val store = MemStore()
        val q = quota(store, enforce = true)
        q.recordServerRefusal(60)
        repeat(5) { q.tryAcquire() }
        now += 61_000
        repeat(3) { assertEquals(NarrationQuota.Decision.Allowed(false), q.tryAcquire()) }
        assertTrue(q.tryAcquire() is NarrationQuota.Decision.DailyLimit)
    }
}
