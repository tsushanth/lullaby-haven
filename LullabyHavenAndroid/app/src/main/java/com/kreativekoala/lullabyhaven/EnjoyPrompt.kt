package com.kreativekoala.lullabyhaven

import android.app.Activity
import android.app.Application
import android.content.Context
import com.kreativekoala.enjoy.HttpSink
import com.kreativekoala.enjoy.Enjoy

/**
 * App glue for "Enjoying Lullaby Haven?" (RatingKit-Android `:enjoy`). The module owns eligibility: any finished session counts,
 * from the first one; at most once per app session and only in an app session with a success; after Yes 3 days, after No
 * 3 days, after a dismissal the next session. Never in a session where the Play review card was asked or the WhatsNew card
 * showed.
 *
 * Successes: a story heard to the end (PlayerManager) and a sleep timer that faded the sound out (SleepTimer), next to
 * NightSuccess.record; and, because those usually happen at night with the screen off, the first daytime open that hands kept
 * night sessions to RatingKit (MainActivity.onResume, NightSuccess.replayIfDaytime). The question is offered only on Tonight,
 * right after RatingKit.askIfPending, and only when the review card itself would be allowed: daytime, with nothing playing and
 * no timer running ([gate], the same ReviewTiming check). Never at night.
 *
 * Sink: HttpSink from 1.2.15 (coverage gap 2026-12-25; Play Data safety declares app interactions and optional user-generated
 * content, privacy page updated). After "No" the card shows reasons and Send only (allowText = false, no text box, kids app):
 * Send posts the answer and the tapped reason ids (never text) to kreativekoala.llc/api/feedback with the app version, locale,
 * placement, last finished action and device facts (no install, account or advertising ID). "Email us for a reply" stays
 * (replyEmail). Up to 1.2.14: EmailSink (Send opened the mail app).
 */
object EnjoyPrompt {
    const val PLACEMENT_TONIGHT = "tonight"

    @Volatile private var gate: () -> Boolean = { false }

    fun init(app: Application, gate: () -> Boolean) {
        this.gate = gate
        Enjoy.init(app, config(app.getString(R.string.app_name)))
        // What the person just did (story load / play, sleep timer, voice sample: outcome, short code, wait) rides on every
        // Yes / No, so a No without reasons still says what happened (feedback/Trail.kt). Ids, codes and timings only.
        com.kreativekoala.enjoy.SessionTrail.init(app)
        Enjoy.setContextProvider { com.kreativekoala.enjoy.SessionTrail.snapshot() }
        // The one Enjoy event listener is set in feedback.RatingCounters.init (device log "EnjoyEvents" + id-free counters).
        // Enjoy keeps only the last listener, so none is set here.
    }

    /** allowText = false: a kids app, so the No step shows reasons and Send only, never a text box (owner-approved 2026-12-24). */
    internal fun config(appName: String) = Enjoy.Config(
        appName = appName,
        sink = HttpSink(),
        replyEmail = "support@kreativekoala.llc",
        allowText = false,
    )

    fun recordSuccess(context: Context, action: String? = null) = Enjoy.recordSuccess(context, action)

    fun maybeShow(activity: Activity?, placement: String) {
        if (activity == null || !runCatching { gate() }.getOrDefault(false)) return
        Enjoy.maybeShow(activity, placement)
    }
}
