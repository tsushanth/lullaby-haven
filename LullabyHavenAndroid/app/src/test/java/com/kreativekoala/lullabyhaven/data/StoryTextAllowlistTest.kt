package com.kreativekoala.lullabyhaven.data

import com.kreativekoala.lullabyhaven.domain.model.BedtimeStory
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/**
 * docs/tts-text-allowlist.txt lists the SHA-256 of every story text the app sends to the gateway (one per line,
 * "<hex>  <storyId>"). The gateway can refuse any other text for this app id (docs/tts-quota-contract.md). The file is
 * checked here so it cannot drift from the catalog. Regenerate with: UPDATE_TTS_ALLOWLIST=1 ./gradlew :app:testDebugUnitTest --tests '*StoryTextAllowlistTest'
 */
class StoryTextAllowlistTest {
    private fun sha256(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    private fun expected() = BedtimeStory.allStories.sortedBy { it.id }.joinToString("\n", postfix = "\n") { "${sha256(it.body)}  ${it.id}" }

    @Test fun allowlistMatchesTheCatalog() {
        val file = File("../../docs/tts-text-allowlist.txt")
        if (System.getenv("UPDATE_TTS_ALLOWLIST") == "1") file.writeText(expected())
        assertEquals(expected(), file.readText())
    }

    @Test fun everyStoryIsShortEnoughForOneRequest() {
        for (s in BedtimeStory.allStories) assertEquals("${s.id} is over 20000 characters", true, s.body.length <= 20_000)
    }
}
