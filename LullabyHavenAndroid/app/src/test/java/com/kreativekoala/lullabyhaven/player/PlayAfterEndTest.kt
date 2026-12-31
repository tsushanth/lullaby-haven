package com.kreativekoala.lullabyhaven.player

import androidx.media3.common.Player
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Play on a story that was heard to the end used to do nothing (phone check 12-31): it must start again from the top. */
class PlayAfterEndTest {
    @Test fun endedStoryRewindsBeforePlay() = assertTrue(PlayerManager.needsRewind(Player.STATE_ENDED))

    @Test fun otherStatesPlayFromWhereTheyAre() {
        listOf(Player.STATE_IDLE, Player.STATE_BUFFERING, Player.STATE_READY).forEach { assertFalse(PlayerManager.needsRewind(it)) }
    }
}
