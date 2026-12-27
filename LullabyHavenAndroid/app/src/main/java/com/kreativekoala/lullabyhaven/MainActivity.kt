package com.kreativekoala.lullabyhaven

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.kreativekoala.lullabyhaven.ui.navigation.LullabyHavenNavGraph
import com.kreativekoala.lullabyhaven.ui.theme.LullabyHavenTheme
import com.kreativekoala.ratingkit.RatingKit
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    /** Story to open (and play) after a tap on the bedtime notice; NavGraph navigates and clears it. */
    private val pendingStory = androidx.compose.runtime.mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Records the first-open date only; it never asks. Not repeated on a recreate.
        if (savedInstanceState == null) RatingKit.trackAppOpen(this)
        // "What kept you away?" after 14+ days away (asked once, dismissible; daytime with nothing playing only).
        if (savedInstanceState == null) com.kreativekoala.lullabyhaven.feedback.ExitFeedback.onColdStart(this)
        // No notification permission at launch (owner 2026-12-25): it is asked from the bedtime reminder offer or its switch.
        com.kreativekoala.lullabyhaven.bedtime.BedtimeReminder.schedule(this)
        if (savedInstanceState == null) handleNotifIntent(intent)
        setContent {
            LullabyHavenTheme {
                com.kreativekoala.lullabyhaven.feedback.ExitFeedbackHost()
                Surface(modifier = Modifier.fillMaxSize()) {
                    LullabyHavenNavGraph(
                        pendingStoryId = pendingStory.value,
                        onPendingStoryOpened = { pendingStory.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotifIntent(intent)
    }

    /** Bedtime notice tap: start the last sounds mix (or open and play the last story) with the last timer length. */
    private fun handleNotifIntent(intent: android.content.Intent?) {
        val start = com.kreativekoala.lullabyhaven.bedtime.BedtimeReminder.consumeLaunch(intent)
        val app = application as? LullabyHavenApplication
        if (start != null && app != null) {
            try {
                if (start.kind == com.kreativekoala.lullabyhaven.bedtime.LastSession.SOUNDS) {
                    val mixer = app.mixer.get()
                    if (mixer.state.value.activeKinds.isEmpty()) {
                        com.kreativekoala.lullabyhaven.bedtime.LastSession.soundKinds(start.value)
                            .forEach { mixer.setLevel(it, com.kreativekoala.lullabyhaven.ui.night.NightViewModel.DEFAULT_LEVEL) }
                    }
                    mixer.start()
                } else {
                    pendingStory.value = start.value
                }
                app.sleepTimer.get().start(start.minutes * 60_000L)
            } catch (_: Throwable) {
            }
        }
        // Debug builds only (phone tests): `adb shell am start -n <pkg>/com.kreativekoala.lullabyhaven.MainActivity --ez debug_bedtime_notice true`
        // fires the bedtime alarm in ~20 s with the time window skipped, so the notice can be seen with the app closed.
        if (BuildConfig.DEBUG && intent?.getBooleanExtra("debug_bedtime_notice", false) == true) {
            intent.removeExtra("debug_bedtime_notice")
            com.kreativekoala.lullabyhaven.bedtime.BedtimeReminder.scheduleDebug(this)
        }
    }

    override fun onResume() {
        super.onResume()
        // The first daytime open after a night session: hand that session to RatingKit so Tonight can ask (quiet daytime only),
        // and to "Enjoying Lullaby Haven?", which only offers itself in an app session with a finished session.
        if (com.kreativekoala.lullabyhaven.rating.NightSuccess.replayIfDaytime(this) > 0) EnjoyPrompt.recordSuccess(this, "night_session")
        com.kreativekoala.lullabyhaven.feedback.ExitFeedback.onVisible(this, true)
    }

    override fun onPause() {
        com.kreativekoala.lullabyhaven.feedback.ExitFeedback.onVisible(this, false)
        super.onPause()
    }
}
