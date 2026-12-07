package com.kreativekoala.lullabyhaven.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.kreativekoala.lullabyhaven.MainActivity
import com.kreativekoala.lullabyhaven.R
import com.kreativekoala.lullabyhaven.audio.SleepTimer
import com.kreativekoala.lullabyhaven.audio.SleepTimerMath
import com.kreativekoala.lullabyhaven.audio.SoundMixer
import com.kreativekoala.lullabyhaven.ui.night.formatCountdown
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Foreground service that keeps the sound mixer playing with the screen off. */
@AndroidEntryPoint
class SoundService : Service() {

    @Inject lateinit var mixer: SoundMixer
    @Inject lateinit var timer: SleepTimer

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watcher: Job? = null

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { mixer.stop() }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        registerReceiver(noisyReceiver, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.notif_channel_name), NotificationManager.IMPORTANCE_LOW)
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            mixer.stop()
        }
        startForeground(NOTIF_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        if (watcher == null) {
            watcher = scope.launch {
                mixer.state.collect { s ->
                    if (!s.isPlaying) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
            // Show the sleep timer on the lock screen; rounded to whole minutes so it reposts at most once a minute.
            scope.launch {
                timer.state.map { SleepTimerMath.notificationRemainingMs(it) }
                    .distinctUntilChanged()
                    .collect { remaining ->
                        // Never repost after playback stopped, or the notification would outlive the service.
                        if (mixer.state.value.isPlaying) {
                            getSystemService(NotificationManager::class.java)
                                .notify(NOTIF_ID, buildNotification(remaining))
                        }
                    }
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(timerRemainingMs: Long? = null): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, SoundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_moon)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(
                if (timerRemainingMs != null) getString(R.string.timer_remaining, formatCountdown(timerRemainingMs))
                else getString(R.string.notif_playing)
            )
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .addAction(0, getString(R.string.notif_stop), stop)
            .build()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(noisyReceiver) }
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "sleep_sounds"
        private const val NOTIF_ID = 42
        const val ACTION_STOP = "com.kreativekoala.lullabyhaven.STOP_SOUNDS"
    }
}
