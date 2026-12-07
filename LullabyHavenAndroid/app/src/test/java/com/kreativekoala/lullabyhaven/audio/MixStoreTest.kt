package com.kreativekoala.lullabyhaven.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MixStoreTest {

    @Test fun encodeThenDecodeRoundTrips() {
        val mix = mapOf(SoundKind.RAIN to 0.6f, SoundKind.FAN to 1f, SoundKind.OCEAN to 0.05f)
        assertEquals(mix, MixStore.decode(MixStore.encode(mix)))
    }

    @Test fun emptyMixRoundTripsToEmpty() {
        assertTrue(MixStore.decode(MixStore.encode(emptyMap())).isEmpty())
        assertTrue(MixStore.decode(null).isEmpty())
    }

    @Test fun unknownKindsAndBadValuesAreDroppedAndLevelsClamped() {
        val decoded = MixStore.decode("RAIN=1.7;THUNDER=0.5;FAN=-0.2;OCEAN=abc;WHITE=NaN;garbage;PINK=0.3")
        assertEquals(mapOf(SoundKind.RAIN to 1f, SoundKind.PINK to 0.3f), decoded)
    }

    @Test fun corruptValueFallsBackToEmpty() {
        assertTrue(MixStore.decode(";;==;\u0000").isEmpty())
    }
}
