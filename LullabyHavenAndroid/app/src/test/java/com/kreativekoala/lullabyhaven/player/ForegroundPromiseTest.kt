package com.kreativekoala.lullabyhaven.player

import android.content.Intent
import androidx.media3.common.Player
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Same crash as ReadAloud h-e3e87c38d9 (ListenAI #394): Media3's notification Play button starts the service with a
 * foreground promise, and a press that plays nothing never reached startForeground.
 */
class ForegroundPromiseTest {

    @Test fun notificationPressMayCarryAForegroundPromise() {
        assertTrue(ForegroundPromise.startMayRequireForeground(26, Intent.ACTION_MEDIA_BUTTON))
        assertTrue(ForegroundPromise.startMayRequireForeground(35, Intent.ACTION_MEDIA_BUTTON))
    }

    @Test fun appsOwnStartCarriesNoForegroundPromise() {
        assertFalse(ForegroundPromise.startMayRequireForeground(35, null))
        assertFalse(ForegroundPromise.startMayRequireForeground(35, "androidx.media3.session.MediaSessionService"))
        assertFalse(ForegroundPromise.startMayRequireForeground(25, Intent.ACTION_MEDIA_BUTTON))
    }

    @Test fun serviceStaysForegroundOnlyIfThePressStartedAudio() {
        assertTrue(ForegroundPromise.staysForegroundAfterPress(true, Player.STATE_READY))
        assertTrue(ForegroundPromise.staysForegroundAfterPress(true, Player.STATE_BUFFERING))
        assertFalse(ForegroundPromise.staysForegroundAfterPress(true, Player.STATE_ENDED))
        assertFalse(ForegroundPromise.staysForegroundAfterPress(true, Player.STATE_IDLE))
        assertFalse(ForegroundPromise.staysForegroundAfterPress(false, Player.STATE_READY))
    }

    @Test fun serviceKeepsThePromiseBeforeMedia3HandlesThePress() {
        val src = listOf(
            File("src/main/java/com/kreativekoala/lullabyhaven/player/PlaybackService.kt"),
            File("app/src/main/java/com/kreativekoala/lullabyhaven/player/PlaybackService.kt"),
        ).first { it.exists() }.readText()
        val onStart = src.substringAfter("override fun onStartCommand(").substringBefore("private val demoteIfNotPlaying")
        val promote = onStart.indexOf("promoteNow()")
        assertTrue("onStartCommand must promote a notification Play press", promote >= 0)
        assertTrue("promotion must come before Media3's onStartCommand", promote < onStart.indexOf("super.onStartCommand("))
        val onCreate = src.substringAfter("override fun onCreate()").substringBefore("override fun onStartCommand")
        assertFalse("onCreate must not stop the service", onCreate.contains("stopSelf"))
    }
}
