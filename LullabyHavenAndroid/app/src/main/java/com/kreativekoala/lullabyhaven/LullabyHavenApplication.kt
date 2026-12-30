package com.kreativekoala.lullabyhaven

import android.app.Application
import android.util.Log
import com.kreativekoala.lullabyhaven.audio.SleepTimer
import com.kreativekoala.lullabyhaven.audio.SoundMixer
import com.kreativekoala.lullabyhaven.player.PlayerManager
import com.kreativekoala.lullabyhaven.rating.ReviewTiming
import com.kreativekoala.ratingkit.RatingKit
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import java.util.Calendar
import javax.inject.Inject

@HiltAndroidApp
class LullabyHavenApplication : Application() {
    // Lazy: the player is only built once something needs it.
    @Inject lateinit var player: Lazy<PlayerManager>
    @Inject lateinit var mixer: Lazy<SoundMixer>
    @Inject lateinit var sleepTimer: Lazy<SleepTimer>

    override fun onCreate() {
        super.onCreate()
        // Device facts on every UserSignalKit answer and counter (robot filtering, owner 2026-12-25). Evaluated on the sender's thread.
        com.kreativekoala.usersignal.WireExtras.supplier = { com.kreativekoala.ratingkit.DeviceTags.fields(this) }
        // The app has no analytics service: review events go to the device log only (adb logcat -s RatingEvents).
        RatingKit.setEventListener { Log.i("RatingEvents", "${it.analyticsName} ${it.analyticsParams}") }
        // The first moment once 1 day has passed since the first open (library default: 2 moments, 2 days).
        RatingKit.init(this, appId = "lullabyhaven", config = ReviewTiming.CONFIG)
        // "Update available / What's new" card (RatingKit-Android :whatsnew): one background feed fetch, silent on failure.
        // Plus Play's in-app update prompt after a daytime finished session (:update; flag kreativekoala.llc/app-flags/<applicationId>.json,
        // missing = off). InAppUpdate starts WhatsNew itself. Events as id-free feature counters (fe_update_prompt_shown, ...; names only).
        com.kreativekoala.update.InAppUpdate.init(
            this,
            com.kreativekoala.update.InAppUpdate.Config(
                analytics = { name, _ -> com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track(name) },
                whatsNewConfig = com.kreativekoala.whatsnew.WhatsNew.Config(notificationSmallIcon = R.drawable.ic_stat_moon),
            )
        )
        // Checked when an ask is due and again just before the card opens. "No" defers it; nothing is used up.
        val quietDaytime = {
            ReviewTiming.mayAsk(
                hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
                storyPlaying = player.get().state.value.isPlaying,
                soundsPlaying = mixer.get().state.value.isPlaying,
                timerRunning = sleepTimer.get().state.value.active
            )
        }
        RatingKit.setAskGate(quietDaytime)
        // "Enjoying Lullaby Haven?" Yes/No (RatingKit-Android :enjoy): same quiet-daytime rule. Never gates the review card.
        EnjoyPrompt.init(this, quietDaytime)
        // Review card and "Enjoying?" events as id-free daily counters (app_lifecycle.prompt_counters): is the card ever reached?
        com.kreativekoala.lullabyhaven.feedback.RatingCounters.init(this)
        // First open and first core action (a story that played to the end or a sleep timer that faded out) as two once-per-install, id-free counters (Activation.kt, dashboard row 26).
        com.kreativekoala.lullabyhaven.feedback.Activation.start(this)
        // Feature counters (tab opened, mix started, story played/finished, sleep timer) as id-free daily counts (FeatureEvents.kt).
        com.kreativekoala.lullabyhaven.feedback.FeatureEvents.start(this)
        // "What kept you away?" (feedback/ExitFeedback.kt): same quiet-daytime rule, never at bedtime or while anything plays.
        com.kreativekoala.lullabyhaven.feedback.ExitFeedback.busy = { !quietDaytime() }
        // Fix notices (RatingKit-Android :notices): "we're fixing a problem you ran into" / "it's fixed", from the fix harness via the
        // failure-reporter Worker. Inert until the Worker serves notices. No ids: this app has no lifecycle install id and no user_ref.
        com.kreativekoala.notices.Notices.init(this, com.kreativekoala.notices.Notices.Config(
            appId = "lullabyhaven",
            analytics = { name, _ -> com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track(name) },
        ))
    }
}
