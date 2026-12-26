package com.kreativekoala.lullabyhaven.bedtime

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kreativekoala.lullabyhaven.MainActivity
import com.kreativekoala.lullabyhaven.R
import com.kreativekoala.lullabyhaven.audio.SoundKind
import com.kreativekoala.lullabyhaven.feedback.RatingCounters
import com.kreativekoala.usersignal.LifecycleEvent
import java.util.Calendar

/**
 * Bedtime reminder (owner Yes 2026-12-25; wording proposed 2026-12-25, awaiting owner OK).
 *
 * - No notification permission at launch any more. The first time a sleep timer runs out while something plays, Tonight
 *   shows the offer "Want a bedtime reminder?"; "Remind me" asks Android 13+ for the permission and turns the reminder on.
 * - Bedtime defaults to the usual time the user starts a session (median of recent session starts, evening-centred);
 *   it can be changed on Tonight > Bedtime reminder. The notice comes 15 minutes before it, at most once a day, and not
 *   when something is already playing.
 * - Notice: "Bedtime soon" / "Tap to start {last sounds or story} with a {N}-minute timer." Tapping starts exactly that.
 * - Scheduled with AlarmManager (inexact, allow-while-idle; no exact-alarm permission), re-armed after each run, at app
 *   start and after a reboot.
 * - Events via the existing id-free counters ([NotifEvents]); no titles or times are sent.
 */
object BedtimeRules {
    const val LEAD_MINUTES = 15
    /** A late alarm (Doze) still posts up to this long after the planned time; later than that it waits for tomorrow. */
    const val LATE_GRACE_MINUTES = 45
    const val DEFAULT_BEDTIME = 20 * 60
    const val MAX_STARTS = 14

    /** Minute of day when the notice is due. */
    fun noticeMinute(bedtimeMinute: Int): Int = Math.floorMod(bedtimeMinute - LEAD_MINUTES, 24 * 60)

    /** Minutes from [nowMinute] forward to [target] (0..1439). */
    fun minutesUntil(nowMinute: Int, target: Int): Int = Math.floorMod(target - nowMinute, 24 * 60)

    /** Minutes since the notice time today (0 = exactly on time); large when it is still ahead. */
    fun minutesLate(nowMinute: Int, bedtimeMinute: Int): Int = Math.floorMod(nowMinute - noticeMinute(bedtimeMinute), 24 * 60)

    fun shouldPost(
        enabled: Boolean,
        permitted: Boolean,
        nowMinute: Int,
        bedtimeMinute: Int,
        today: String,
        lastPostedDay: String?,
        somethingPlaying: Boolean,
        hasSomethingToStart: Boolean,
    ): Boolean = enabled && permitted && !somethingPlaying && hasSomethingToStart && today != lastPostedDay &&
        minutesLate(nowMinute, bedtimeMinute) <= LATE_GRACE_MINUTES

    /**
     * Usual start time: median of recent session starts, with times before noon counted as "after midnight" so 23:30 and
     * 00:30 average to midnight rather than noon. Null with no history.
     */
    fun usualStart(starts: List<Int>): Int? {
        if (starts.isEmpty()) return null
        val shifted = starts.map { if (it < 12 * 60) it + 24 * 60 else it }.sorted()
        val mid = shifted[shifted.size / 2]
        return Math.floorMod(mid, 24 * 60)
    }

    /** Rounded to 5 minutes, so the suggested bedtime reads naturally. */
    fun roundTo5(minute: Int): Int = Math.floorMod(((minute + 2) / 5) * 5, 24 * 60)

    fun shouldOffer(timerFinishedOnce: Boolean, offerDone: Boolean, enabled: Boolean): Boolean =
        timerFinishedOnce && !offerDone && !enabled

    fun appendStart(starts: List<Int>, minute: Int): List<Int> = (starts + minute).takeLast(MAX_STARTS)
}

/** What the reminder offers to start: the last sounds mix or the last story, and the last timer length. */
data class LastSession(val kind: String, val value: String, val title: String, val minutes: Int) {
    fun encode(): String = listOf(kind, value, minutes.toString(), title).joinToString("\u001F")

    companion object {
        const val SOUNDS = "sounds"
        const val STORY = "story"

        fun decode(raw: String?): LastSession? {
            val p = raw?.split("\u001F") ?: return null
            if (p.size < 4) return null
            val minutes = p[2].toIntOrNull()?.takeIf { it in 1..600 } ?: return null
            if (p[0] != SOUNDS && p[0] != STORY) return null
            if (p[1].isBlank()) return null
            return LastSession(p[0], p[1], p[3], minutes)
        }

        fun soundKinds(value: String): List<SoundKind> =
            value.split(',').mapNotNull { runCatching { SoundKind.valueOf(it.trim()) }.getOrNull() }
    }
}

class BedtimePrefs(private val prefs: SharedPreferences) {
    constructor(c: Context) : this(c.getSharedPreferences(NAME, Context.MODE_PRIVATE))

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(v) { prefs.edit().putBoolean("enabled", v).apply() }
    var offerDone: Boolean
        get() = prefs.getBoolean("offer_done", false)
        set(v) { prefs.edit().putBoolean("offer_done", v).apply() }
    var timerFinishedOnce: Boolean
        get() = prefs.getBoolean("timer_finished_once", false)
        set(v) { prefs.edit().putBoolean("timer_finished_once", v).apply() }
    /** Chosen bedtime (minute of day), or -1 to follow the usual start time. */
    var chosenBedtime: Int
        get() = prefs.getInt("bedtime", -1)
        set(v) { prefs.edit().putInt("bedtime", v).apply() }
    var lastPostedDay: String?
        get() = prefs.getString("last_posted_day", null)
        set(v) { prefs.edit().putString("last_posted_day", v).apply() }
    var lastSession: LastSession?
        get() = LastSession.decode(prefs.getString("last_session", null))
        set(v) { prefs.edit().putString("last_session", v?.encode()).apply() }
    var starts: List<Int>
        get() = prefs.getString("starts", "")!!.split(',').mapNotNull { it.toIntOrNull() }
        set(v) { prefs.edit().putString("starts", v.joinToString(",")).apply() }

    /** The bedtime in effect: the chosen one, else the usual start (rounded), else 20:00. */
    val bedtime: Int
        get() = chosenBedtime.takeIf { it in 0 until 24 * 60 }
            ?: BedtimeRules.usualStart(starts)?.let { BedtimeRules.roundTo5(it) }
            ?: BedtimeRules.DEFAULT_BEDTIME

    companion object { private const val NAME = "bedtime_reminder" }
}

object BedtimeReminder {
    const val KIND = "bedtime"
    const val EXTRA_NOTIF_KIND = "com.kreativekoala.lullabyhaven.NOTIF_KIND"
    const val EXTRA_START_KIND = "com.kreativekoala.lullabyhaven.START_KIND"
    const val EXTRA_START_VALUE = "com.kreativekoala.lullabyhaven.START_VALUE"
    const val EXTRA_START_MINUTES = "com.kreativekoala.lullabyhaven.START_MINUTES"
    private const val CHANNEL = "bedtime_reminder"
    private const val NOTIF_ID = 5101
    private const val ALARM_REQ = 5102
    internal const val ACTION_ALARM = "com.kreativekoala.lullabyhaven.BEDTIME_ALARM"

    fun minuteOfDay(cal: Calendar = Calendar.getInstance()) = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    fun today(cal: Calendar = Calendar.getInstance()) =
        "%04d-%02d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))

    fun needsRuntimePermission(c: Context): Boolean =
        Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    fun canPost(c: Context) = !needsRuntimePermission(c) && NotificationManagerCompat.from(c).areNotificationsEnabled()

    /** SleepTimer: the timer ran out while [session] was playing; it started at [startMinute] local time. */
    fun onTimerFinished(c: Context, session: LastSession, startMinute: Int) {
        try {
            val p = BedtimePrefs(c)
            p.lastSession = session
            p.starts = BedtimeRules.appendStart(p.starts, startMinute)
            p.timerFinishedOnce = true
            if (p.enabled) schedule(c)
        } catch (_: Throwable) {
        }
    }

    fun setEnabled(c: Context, on: Boolean) {
        val p = BedtimePrefs(c)
        p.enabled = on
        p.offerDone = true
        NotifEvents.setting(on)
        if (on) schedule(c) else cancel(c)
    }

    fun setBedtime(c: Context, minute: Int) {
        BedtimePrefs(c).chosenBedtime = minute
        if (BedtimePrefs(c).enabled) schedule(c)
    }

    private fun alarmIntent(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, ALARM_REQ, Intent(c, BedtimeReceiver::class.java).setAction(ACTION_ALARM),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Arms the next notice time (inexact; no exact-alarm permission). Safe to call often. */
    fun schedule(c: Context, delayMinutesOverride: Int? = null) {
        try {
            val p = BedtimePrefs(c)
            val am = c.getSystemService(AlarmManager::class.java) ?: return
            if (!p.enabled) { am.cancel(alarmIntent(c)); return }
            val now = Calendar.getInstance()
            var mins = delayMinutesOverride ?: BedtimeRules.minutesUntil(minuteOfDay(now), BedtimeRules.noticeMinute(p.bedtime))
            if (mins == 0 && delayMinutesOverride == null && p.lastPostedDay == today(now)) mins = 24 * 60
            val at = System.currentTimeMillis() + mins * 60_000L - now.get(Calendar.SECOND) * 1000L
            // A 10-minute window (no exact-alarm permission needed): the notice comes 15 to 5 minutes before bedtime. setAndAllowWhileIdle
            // was tried first, but the system gave it a 1-hour window, so the "before bedtime" notice could come up to 45 minutes after it.
            am.setWindow(AlarmManager.RTC_WAKEUP, at.coerceAtLeast(System.currentTimeMillis() + 5_000L), WINDOW_MS, alarmIntent(c))
        } catch (_: Throwable) {
        }
    }

    private const val WINDOW_MS = 10 * 60_000L

    /** Debug builds only (phone tests): fire the alarm in [seconds] s with the time window skipped (switch and permission still apply). */
    fun scheduleDebug(c: Context, seconds: Int = 20) {
        val pi = PendingIntent.getBroadcast(
            c, ALARM_REQ + 1,
            Intent(c, BedtimeReceiver::class.java).setAction(ACTION_ALARM).putExtra(BedtimeReceiver.DEBUG_FORCE, true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        c.getSystemService(AlarmManager::class.java)?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + seconds * 1000L, pi)
    }

    fun cancel(c: Context) {
        try { c.getSystemService(AlarmManager::class.java)?.cancel(alarmIntent(c)) } catch (_: Throwable) { }
    }

    /** The alarm fired: post if the rules allow, then arm tomorrow's. [force] (debug builds) skips the time window. */
    fun onAlarm(c: Context, somethingPlaying: Boolean, force: Boolean = false) {
        try {
            val p = BedtimePrefs(c)
            val now = Calendar.getInstance()
            val session = p.lastSession
            val ok = if (force) p.enabled && canPost(c) && session != null else BedtimeRules.shouldPost(
                enabled = p.enabled, permitted = canPost(c), nowMinute = minuteOfDay(now), bedtimeMinute = p.bedtime,
                today = today(now), lastPostedDay = p.lastPostedDay, somethingPlaying = somethingPlaying,
                hasSomethingToStart = session != null,
            )
            if (ok && session != null) {
                post(c, session)
                p.lastPostedDay = today(now)
            }
        } catch (_: Throwable) {
        }
        schedule(c)
    }

    fun sessionLabel(c: Context, s: LastSession): String = when (s.kind) {
        LastSession.SOUNDS -> LastSession.soundKinds(s.value).joinToString(" + ") { c.getString(it.labelRes) }
        else -> s.title
    }.ifBlank { c.getString(R.string.tab_sounds) }

    private fun post(c: Context, s: LastSession) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            c.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(CHANNEL, c.getString(R.string.notif_bedtime_setting), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = Intent(c, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_NOTIF_KIND, KIND)
            .putExtra(EXTRA_START_KIND, s.kind)
            .putExtra(EXTRA_START_VALUE, s.value)
            .putExtra(EXTRA_START_MINUTES, s.minutes)
        val pi = PendingIntent.getActivity(c, NOTIF_ID, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_moon)
            .setContentTitle(c.getString(R.string.notif_bedtime_title))
            .setContentText(c.getString(R.string.notif_bedtime_body, sessionLabel(c, s), s.minutes))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        @Suppress("MissingPermission") // canPost checked by the caller
        NotificationManagerCompat.from(c).notify(NOTIF_ID, n)
        NotifEvents.shown(KIND)
    }

    /** What a tap on the notice asks MainActivity to start, or null when this launch is not from it. Logs notif_opened once. */
    fun consumeLaunch(intent: Intent?): LastSession? {
        val kind = intent?.getStringExtra(EXTRA_NOTIF_KIND) ?: return null
        intent.removeExtra(EXTRA_NOTIF_KIND)
        if (kind != KIND) return null
        NotifEvents.opened(KIND)
        val sk = intent.getStringExtra(EXTRA_START_KIND) ?: return null
        val sv = intent.getStringExtra(EXTRA_START_VALUE) ?: return null
        val m = intent.getIntExtra(EXTRA_START_MINUTES, 0).takeIf { it > 0 } ?: return null
        return LastSession(sk, sv, "", m)
    }
}

/** Bedtime alarm, plus re-arming after a reboot or a clock/time zone change. */
class BedtimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            BedtimeReminder.ACTION_ALARM -> {
                val app = context.applicationContext as? com.kreativekoala.lullabyhaven.LullabyHavenApplication
                val playing = try {
                    app?.player?.get()?.state?.value?.isPlaying == true || app?.mixer?.get()?.state?.value?.isPlaying == true
                } catch (_: Throwable) { false }
                val force = com.kreativekoala.lullabyhaven.BuildConfig.DEBUG && intent.getBooleanExtra(DEBUG_FORCE, false)
                BedtimeReminder.onAlarm(context, playing, force)
            }
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED ->
                BedtimeReminder.schedule(context)
        }
    }

    companion object { const val DEBUG_FORCE = "debug_force" }
}

/**
 * notif_shown {kind}, notif_opened {kind}, notif_permission {result, source}, notif_setting {enabled} as id-free daily counters
 * (app_lifecycle.prompt_counters, family "pulse"); the server keeps (trigger, event) pairs, so labels are folded into the trigger.
 */
object NotifEvents {
    val SOURCES = setOf("offer", "settings")

    fun triggerShown(kind: String) = "notif_shown_$kind"
    fun triggerOpened(kind: String) = "notif_opened_$kind"
    fun triggerPermission(granted: Boolean, source: String) =
        "notif_permission_${if (granted) "granted" else "denied"}_${if (source in SOURCES) source else "other"}"
    fun triggerSetting(enabled: Boolean) = "notif_setting_${if (enabled) "on" else "off"}"

    fun shown(kind: String) = RatingCounters.count(triggerShown(kind), LifecycleEvent.SHOWN)
    fun opened(kind: String) = RatingCounters.count(triggerOpened(kind), LifecycleEvent.ANSWERED)
    fun permission(granted: Boolean, source: String) = RatingCounters.count(triggerPermission(granted, source), LifecycleEvent.ANSWERED)
    fun setting(enabled: Boolean) = RatingCounters.count(triggerSetting(enabled), LifecycleEvent.ANSWERED)
}
