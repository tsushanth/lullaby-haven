package com.kreativekoala.lullabyhaven.player

import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Exposes the shared story player as a MediaSession: lock-screen controls, notification, and
 * background playback. The player itself is owned by [PlayerManager] (a singleton), so this
 * service must NOT release it, otherwise the next playback would hit a released player.
 */
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject
    lateinit var playerManager: PlayerManager

    private var mediaSession: MediaSession? = null

    private val handler = Handler(Looper.getMainLooper())
    private var promotedWithPlaceholder = false

    override fun onCreate() {
        super.onCreate()
        mediaSession = MediaSession.Builder(this, playerManager.player).build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Keep the foreground promise of a notification Play tap before Media3 handles the key
        // (see ForegroundPromise.startMayRequireForeground): Media3 posts its foreground notification only if audio plays.
        val promoted = ForegroundPromise.startMayRequireForeground(Build.VERSION.SDK_INT, intent?.action) && promoteNow()
        val result = super.onStartCommand(intent, flags, startId)
        if (promoted) {
            // Media3 handles the key on this looper after this method returns; check once it has, and go back to an
            // ordinary notification (as after a pause) if the press did not start playback.
            handler.removeCallbacks(demoteIfNotPlaying)
            handler.postDelayed(demoteIfNotPlaying, ForegroundPromise.PRESS_SETTLE_MS)
        }
        return result
    }

    private val demoteIfNotPlaying = Runnable {
        val p = playerManager.player
        if (!ForegroundPromise.staysForegroundAfterPress(p.playWhenReady, p.playbackState)) {
            if (promotedWithPlaceholder) {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            } else {
                // Keep the media notification, as Media3 does after a pause.
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
            }
        }
    }

    /**
     * Puts the service in the foreground right away with the media notification already on screen (the one whose Play
     * button was tapped), so nothing visible changes; a text-less placeholder on Media3's channel if there is none.
     */
    @OptIn(UnstableApi::class)
    private fun promoteNow(): Boolean {
        val id = DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID
        val shown = getSystemService(NotificationManager::class.java)
            ?.activeNotifications?.firstOrNull { it.id == id }?.notification
        val notification = shown ?: run {
            val channelId = DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID
            NotificationManagerCompat.from(this).createNotificationChannel(
                NotificationChannelCompat.Builder(channelId, NotificationManagerCompat.IMPORTANCE_LOW)
                    .setName(getString(DefaultMediaNotificationProvider.DEFAULT_CHANNEL_NAME_RESOURCE_ID))
                    .build()
            )
            NotificationCompat.Builder(this, channelId)
                .setSmallIcon(androidx.media3.session.R.drawable.media3_notification_small_icon)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .build()
        }
        return try {
            ServiceCompat.startForeground(
                this,
                id,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
            )
            promotedWithPlaceholder = shown == null
            true
        } catch (e: IllegalStateException) {
            // ForegroundServiceStartNotAllowedException: Android refuses only a plain start, which carries no promise.
            Log.w(TAG, "Playback service not promoted for a notification press: ${e.javaClass.simpleName}")
            false
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        // Swiped away from recents: keep narrating only if it is actually playing.
        if (!playerManager.player.playWhenReady) stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(demoteIfNotPlaying)
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    private companion object {
        const val TAG = "PlaybackService"
    }
}

/**
 * Media3 1.5.1 builds the media notification's Play button (a play/pause press while paused) with
 * PendingIntent.getForegroundService on Android 8+, so a tap on it (notification shade, lock screen, a paired watch)
 * starts [PlaybackService] with a foreground promise. MediaSessionService only passes the key to the player and posts its
 * notification as foreground if audio then plays; a press that plays nothing (story ended, player idle) gets the app
 * killed with ForegroundServiceDidNotStartInTimeException (ReadAloud h-e3e87c38d9, ListenAI #394).
 */
object ForegroundPromise {
    /** How long after a notification Play press the service checks whether audio started. */
    const val PRESS_SETTLE_MS = 1_000L

    /**
     * Whether a start may carry a foreground promise. The service cannot tell which start carried it, so every
     * media-button start counts; the app's own binding through a MediaController carries no action and never counts.
     */
    fun startMayRequireForeground(sdkInt: Int, action: String?): Boolean =
        sdkInt >= 26 && action == Intent.ACTION_MEDIA_BUTTON

    /** Same rule Media3 uses for its own foreground notification: play requested and ready or buffering. */
    fun staysForegroundAfterPress(playWhenReady: Boolean, playbackState: Int): Boolean =
        playWhenReady && (playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING)
}
