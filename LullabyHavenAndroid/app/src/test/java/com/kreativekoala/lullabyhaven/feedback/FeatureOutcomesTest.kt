package com.kreativekoala.lullabyhaven.feedback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureOutcomesTest {
    @Test fun voiceRecordingFailsWhenNoFileEmptyFileOrTooShort() {
        assertEquals("voice_recorded", FeatureOutcomes.voiceRecording(fileBytes = 40_000, durationMs = 5_000))
        assertEquals("voice_record_fail", FeatureOutcomes.voiceRecording(fileBytes = null, durationMs = 5_000))
        assertEquals("voice_record_fail", FeatureOutcomes.voiceRecording(fileBytes = 0, durationMs = 5_000))
        assertEquals("voice_record_fail", FeatureOutcomes.voiceRecording(fileBytes = 40_000, durationMs = 900))
    }

    @Test fun failureNamesAreCountedAndFitTheCounterShape() {
        val shape = Regex("^[a-z0-9_]{1,30}$")
        listOf(FeatureOutcomes.STORY_LOAD_FAILED, FeatureOutcomes.VOICE_RECORDED, FeatureOutcomes.VOICE_RECORD_FAIL)
            .forEach { assertTrue(it, shape.matches(it)) }
        val sent = mutableListOf<Pair<String, Int>>()
        val store = object : FeatureEvents.Store {
            val m = linkedMapOf<String, Int>()
            override fun all(): Map<String, Int> = LinkedHashMap(m)
            override fun set(name: String, n: Int) { if (n <= 0) m.remove(name) else m[name] = n }
        }
        val b = FeatureEvents.Batcher(store) { t, n -> sent += t to n; true }
        b.add(FeatureOutcomes.STORY_LOAD_FAILED); b.add(FeatureOutcomes.VOICE_RECORD_FAIL)
        b.flush()
        assertEquals(listOf("fe_story_load_failed" to 1, "fe_voice_record_fail" to 1), sent)
    }
}
