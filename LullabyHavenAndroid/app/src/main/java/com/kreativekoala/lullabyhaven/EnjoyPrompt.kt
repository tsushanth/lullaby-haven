package com.kreativekoala.lullabyhaven

import android.app.Activity
import android.app.Application
import android.content.Context
import com.kreativekoala.enjoy.EmailSink
import com.kreativekoala.enjoy.Enjoy

/**
 * App glue for "Enjoying Lullaby Haven?" (RatingKit-Android `:enjoy`). The module owns eligibility: any finished session counts,
 * from the first one; at most once per app session and only in an app session with a success; after Yes 14 days, after No
 * 3 days, after a dismissal the next session. Never in a session where the Play review card was asked or the WhatsNew card
 * showed.
 *
 * Successes: a story heard to the end (PlayerManager) and a sleep timer that faded the sound out (SleepTimer), next to
 * NightSuccess.record; and, because those usually happen at night with the screen off, the first daytime open that hands kept
 * night sessions to RatingKit (MainActivity.onResume, NightSuccess.replayIfDaytime). The question is offered only on Tonight,
 * right after RatingKit.askIfPending, and only when the review card itself would be allowed: daytime, with nothing playing and
 * no timer running ([gate], the same ReviewTiming check). Never at night.
 *
 * Sink: EmailSink. Play Data safety declares only device IDs for this app, so nothing is sent by the app. After "No" the card
 * shows reasons and Send only (allowText = false, no text box); Send opens the person's mail app addressed to support with
 * the picked reasons, and they decide whether to send it.
 */
object EnjoyPrompt {
    const val PLACEMENT_TONIGHT = "tonight"

    @Volatile private var gate: () -> Boolean = { false }

    fun init(app: Application, gate: () -> Boolean) {
        this.gate = gate
        Enjoy.init(app, config(app.getString(R.string.app_name)))
        // The one Enjoy event listener is set in feedback.RatingCounters.init (device log "EnjoyEvents" + id-free counters).
        // Enjoy keeps only the last listener, so none is set here.
    }

    /** allowText = false: a kids app, so the No step shows reasons and Send only, never a text box (owner-approved 2026-12-24). */
    internal fun config(appName: String) = Enjoy.Config(
        appName = appName,
        sink = EmailSink("support@kreativekoala.llc"),
        replyEmail = "support@kreativekoala.llc",
        allowText = false,
    )

    fun recordSuccess(context: Context, action: String? = null) = Enjoy.recordSuccess(context, action)

    fun maybeShow(activity: Activity?, placement: String) {
        if (activity == null || !runCatching { gate() }.getOrDefault(false)) return
        Enjoy.maybeShow(activity, placement)
    }
}
