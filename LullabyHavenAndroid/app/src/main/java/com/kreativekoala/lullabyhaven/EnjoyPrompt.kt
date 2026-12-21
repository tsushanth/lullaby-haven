package com.kreativekoala.lullabyhaven

import android.app.Activity
import android.app.Application
import android.content.Context
import android.util.Log
import com.kreativekoala.enjoy.EmailSink
import com.kreativekoala.enjoy.Enjoy

/**
 * App glue for "Enjoying Lullaby Haven?" (RatingKit-Android `:enjoy`). The module owns eligibility (3 finished sessions on 3
 * different days, or 5 in total; once per install; never after an answer or two dismissals) and keeps apart from the Play
 * review ask and the WhatsNew card (one prompt per session).
 *
 * Successes are the moments RatingKit remembers (a story heard to the end, a sleep timer that faded the sound out). The
 * question is offered only on Tonight, right after RatingKit.askIfPending, and only when the review card itself would be
 * allowed: daytime, with nothing playing and no timer running ([gate], the same ReviewTiming check). Never at night.
 *
 * Sink: EmailSink. Play Data safety declares only device IDs for this app, so nothing is sent by the app; a "No" with text
 * opens the person's mail app addressed to support, and they decide whether to send it.
 */
object EnjoyPrompt {
    const val PLACEMENT_TONIGHT = "tonight"

    @Volatile private var gate: () -> Boolean = { false }

    fun init(app: Application, gate: () -> Boolean) {
        this.gate = gate
        Enjoy.init(app, Enjoy.Config(appName = app.getString(R.string.app_name), sink = EmailSink("support@kreativekoala.llc"), replyEmail = "support@kreativekoala.llc"))
        // No analytics service in this app: events go to the device log only (adb logcat -s EnjoyEvents).
        Enjoy.setEventListener { name, params -> Log.i("EnjoyEvents", "$name $params") }
    }

    fun recordSuccess(context: Context) = Enjoy.recordSuccess(context)

    fun maybeShow(activity: Activity?, placement: String) {
        if (activity == null || !runCatching { gate() }.getOrDefault(false)) return
        Enjoy.maybeShow(activity, placement)
    }
}
