package com.kreativekoala.lullabyhaven.feedback

import android.content.Context
import android.os.Build
import com.kreativekoala.lullabyhaven.BuildConfig
import com.kreativekoala.usersignal.CounterEvent
import com.kreativekoala.usersignal.FormFamily
import com.kreativekoala.usersignal.LifecycleEvent
import com.kreativekoala.usersignal.Payload
import com.kreativekoala.usersignal.TransportResult
import com.kreativekoala.usersignal.Transports
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Which features are used? Id-free feature counters (owner Yes 2026-12-26, feature events). Each use adds 1 to a local count
 * per feature name; the counts are sent in batches as `fe_<name>` counters (family pulse, event shown) to the same endpoint and
 * key as [Activation] and [RatingCounters] (Supabase app_lifecycle.prompt_counters, app [ExitFeedback.APP_ID]). The body holds
 * the counter name, the count and the WireExtras device facts (for robot filtering): no install id, no content, no free text.
 * Names are fixed codes from this app.
 *
 * Debug builds send nothing; robots and non-Play installs are tagged ".robot" on the trigger (RobotDevice). Counts that cannot be
 * sent (offline) stay on the phone and go with the next batch, so nothing is lost. At most 50 per counter per request.
 */
object FeatureEvents {
    const val PREFIX = "fe_"
    private const val PREFS = "feature_counters"
    private const val DEBOUNCE_SECONDS = 20L
    private val NAME = Regex("^[a-z0-9_]{1,30}$")

    /** Local counts: feature name -> uses not yet sent. */
    interface Store {
        fun all(): Map<String, Int>
        fun set(name: String, n: Int)
    }

    /** Pure counting and batching (unit tested). [send] gets (trigger, n) and returns true when the batch is done. */
    class Batcher(private val store: Store, private val send: (String, Int) -> Boolean) {
        private val oncePerVisit = mutableSetOf<String>()

        /** One use of [name]. Unknown shapes are ignored, and a single name never holds more than [MAX_PENDING] unsent uses. */
        fun add(name: String) {
            if (!NAME.matches(name)) return
            val n = store.all()[name] ?: 0
            if (n < MAX_PENDING) store.set(name, n + 1)
        }

        /** Counts [name] only the first time since the last [newVisit] (e.g. one live conversion per screen visit). */
        fun addOncePerVisit(name: String) {
            if (oncePerVisit.add(name)) add(name)
        }

        fun newVisit() = oncePerVisit.clear()

        /** Sends every pending count in chunks of [MAX_PER_SEND]; a chunk that fails stays pending for the next flush. */
        fun flush() {
            for ((name, pending) in store.all()) {
                var left = pending
                while (left > 0) {
                    val k = minOf(left, MAX_PER_SEND)
                    if (!send(PREFIX + name, k)) return
                    left -= k
                    store.set(name, left)
                }
            }
        }

        companion object {
            const val MAX_PER_SEND = 50
            const val MAX_PENDING = 500
        }
    }

    private val io = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "feature-counters").apply { isDaemon = true } }
    @Volatile private var batcher: Batcher? = null
    @Volatile private var flushQueued = false

    /** Call once from app start (after RatingCounters.init). Never throws, never blocks. */
    fun start(context: Context) {
        try {
            if (BuildConfig.DEBUG || Build.VERSION.SDK_INT < 26 || BuildConfig.EXIT_FEEDBACK_KEY.isBlank()) return
            val app = context.applicationContext
            val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val store = object : Store {
                override fun all(): Map<String, Int> = prefs.all.mapNotNull { (k, v) -> (v as? Int)?.let { k to it } }.toMap()
                override fun set(name: String, n: Int) {
                    if (n <= 0) prefs.edit().remove(name).apply() else prefs.edit().putInt(name, n).apply()
                }
            }
            val robot = com.kreativekoala.ratingkit.RobotDevice.reason(app)
            batcher = Batcher(store) { trigger, n -> deliver(com.kreativekoala.ratingkit.RobotDevice.tagTrigger(trigger, robot), n) }
            scheduleFlush(0)
        } catch (_: Throwable) {
        }
    }

    /** One use of a feature. Safe from any thread; never throws. */
    fun track(name: String) = onIo { it.add(name) }

    /** One use of a feature, counted once per screen visit (see [newVisit]). */
    fun trackOncePerVisit(name: String) = onIo { it.addOncePerVisit(name) }

    /** The user moved to another screen: [trackOncePerVisit] names count again. */
    fun newVisit() = onIo { it.newVisit() }

    private fun onIo(block: (Batcher) -> Unit) {
        val b = batcher ?: return
        try {
            // Runs on the single io thread, so a flush already queued for later also carries this use.
            io.execute { try { block(b); scheduleFlush(DEBOUNCE_SECONDS) } catch (_: Throwable) {} }
        } catch (_: Throwable) {
        }
    }

    private fun scheduleFlush(delaySeconds: Long) {
        if (flushQueued) return
        flushQueued = true
        io.schedule({
            flushQueued = false
            try { batcher?.flush() } catch (_: Throwable) {}
        }, delaySeconds, TimeUnit.SECONDS)
    }

    private fun deliver(trigger: String, n: Int): Boolean {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())
        val payload = Payload.CounterPayload(CounterEvent(ExitFeedback.APP_ID, day, FormFamily.PULSE, trigger, LifecycleEvent.SHOWN, n))
        return when (Transports.create(ExitFeedback.BASE_URL, BuildConfig.EXIT_FEEDBACK_KEY).send(payload)) {
            is TransportResult.Retry -> false
            else -> true
        }
    }
}
