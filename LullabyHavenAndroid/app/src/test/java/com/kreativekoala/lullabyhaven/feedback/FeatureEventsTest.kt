package com.kreativekoala.lullabyhaven.feedback

import org.junit.Assert.assertEquals
import org.junit.Test

class FeatureEventsTest {
    private class MapStore : FeatureEvents.Store {
        val m = linkedMapOf<String, Int>()
        override fun all(): Map<String, Int> = LinkedHashMap(m)
        override fun set(name: String, n: Int) { if (n <= 0) m.remove(name) else m[name] = n }
    }

    @Test fun countsAreBatchedPerNameWithPrefix() {
        val store = MapStore(); val sent = mutableListOf<Pair<String, Int>>()
        val b = FeatureEvents.Batcher(store) { t, n -> sent += t to n; true }
        repeat(3) { b.add("calc_done_standard") }
        b.add("mode_opened_units")
        b.flush()
        assertEquals(listOf("fe_calc_done_standard" to 3, "fe_mode_opened_units" to 1), sent)
        assertEquals(emptyMap<String, Int>(), store.all())
        b.flush()
        assertEquals(2, sent.size) // nothing left to send
    }

    @Test fun largeCountsGoInChunksOfFifty() {
        val sent = mutableListOf<Int>()
        val b = FeatureEvents.Batcher(MapStore()) { _, n -> sent += n; true }
        repeat(120) { b.add("calc_done_standard") }
        b.flush()
        assertEquals(listOf(50, 50, 20), sent)
    }

    @Test fun failedSendKeepsTheRestForTheNextFlush() {
        val store = MapStore(); var online = false; val sent = mutableListOf<Pair<String, Int>>()
        val b = FeatureEvents.Batcher(store) { t, n -> if (online) { sent += t to n; true } else false }
        b.add("history_reuse"); b.add("history_reuse")
        b.flush()
        assertEquals(mapOf("history_reuse" to 2), store.all())
        online = true
        b.flush()
        assertEquals(listOf("fe_history_reuse" to 2), sent)
    }

    @Test fun badNamesAreIgnoredAndPendingIsCapped() {
        val store = MapStore()
        val b = FeatureEvents.Batcher(store) { _, _ -> false }
        b.add("Has Space"); b.add(""); b.add("x".repeat(31)); b.add("é")
        assertEquals(emptyMap<String, Int>(), store.all())
        repeat(FeatureEvents.Batcher.MAX_PENDING + 10) { b.add("calc_done_standard") }
        assertEquals(FeatureEvents.Batcher.MAX_PENDING, store.all()["calc_done_standard"])
    }

    @Test fun oncePerVisitCountsOnlyFirstUseUntilNewVisit() {
        val store = MapStore()
        val b = FeatureEvents.Batcher(store) { _, _ -> true }
        b.addOncePerVisit("convert_units"); b.addOncePerVisit("convert_units")
        assertEquals(1, store.all()["convert_units"])
        b.newVisit(); b.addOncePerVisit("convert_units")
        assertEquals(2, store.all()["convert_units"])
    }
}
