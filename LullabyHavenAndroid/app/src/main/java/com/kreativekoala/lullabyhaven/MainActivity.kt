package com.kreativekoala.lullabyhaven

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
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
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* playback works either way */ }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Records the first-open date only; it never asks. Not repeated on a recreate.
        if (savedInstanceState == null) RatingKit.trackAppOpen(this)
        // "What kept you away?" after 14+ days away (asked once, dismissible; daytime with nothing playing only).
        if (savedInstanceState == null) com.kreativekoala.lullabyhaven.feedback.ExitFeedback.onColdStart(this)
        requestNotificationPermission()
        setContent {
            LullabyHavenTheme {
                com.kreativekoala.lullabyhaven.feedback.ExitFeedbackHost()
                Surface(modifier = Modifier.fillMaxSize()) {
                    LullabyHavenNavGraph()
                }
            }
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
