@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.kreativekoala.lullabyhaven.ui.night

import android.app.Activity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kreativekoala.lullabyhaven.R
import com.kreativekoala.ratingkit.RatingKit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kreativekoala.lullabyhaven.audio.MixerState
import com.kreativekoala.lullabyhaven.audio.SleepTimerState

private val TIMER_CHOICES = listOf(15, 30, 45, 60, 90)
private const val SUPPORT_EMAIL = "support@kreativekoala.llc"

@Composable
fun TonightScreen(
    onOpenSounds: () -> Unit,
    onOpenStories: () -> Unit,
    viewModel: NightViewModel = hiltViewModel()
) {
    val mix by viewModel.mix.collectAsState()
    val timer by viewModel.timerState.collectAsState()
    com.kreativekoala.lullabyhaven.ui.ShowNotices(viewModel.notices)
    AskForReviewAfterASession()
    // "Update available / What's new" card: only while nothing plays (no sounds, story or sleep timer).
    val whatsNewActivity = LocalContext.current as? Activity
    val idle = !mix.isPlaying && !timer.active
    // Bedtime reminder: offer once after the first finished sleep timer (shown only while nothing plays), plus its settings card.
    val bedtime = com.kreativekoala.lullabyhaven.bedtime.rememberBedtimeUiState()
    val bedtimeContext = LocalContext.current
    LaunchedEffect(idle) { bedtime.refresh(bedtimeContext) }
    LaunchedEffect(idle) {
        if (!idle || whatsNewActivity == null) return@LaunchedEffect
        delay(1_500)
        val storyPlaying = (whatsNewActivity.application as? com.kreativekoala.lullabyhaven.LullabyHavenApplication)
            ?.player?.get()?.state?.value?.isPlaying == true
        // Play's update dialog after a daytime finished session, otherwise WhatsNew's card (RatingKit-Android :update shows it).
        if (!storyPlaying) {
            (whatsNewActivity as? androidx.activity.ComponentActivity)
                ?.let { com.kreativekoala.update.InAppUpdate.onHomeResumed(it) }
            // Fix notice card, after the other prompts; never in a session where one of them showed (the kit enforces it).
            com.kreativekoala.notices.Notices.maybeShow(whatsNewActivity)
        }
    }
    // Leaving Tonight, or something starting to play, cancels this visit's pending card / Play prompt.
    androidx.compose.runtime.DisposableEffect(idle) {
        onDispose { if (idle) com.kreativekoala.update.InAppUpdate.onHomeLeft() }
    }

    val feedbackContext = LocalContext.current
    TonightContent(
        mix = mix,
        timer = timer,
        onStartTimer = viewModel::startTimer,
        onCancelTimer = viewModel::cancelTimer,
        onTogglePlayback = viewModel::togglePlayback,
        onOpenSounds = onOpenSounds,
        onOpenStories = onOpenStories,
        onSendFeedback = {
            // "Send feedback": one quick question (feedback/ExitFeedback.kt, exit_settings form).
            // The question can be held back (answered, "don't ask again", quiet period): then offer email, and if
            // there is no email app either, show the address.
            if (!com.kreativekoala.lullabyhaven.feedback.ExitFeedback.onSettingsFeedback(feedbackContext)) {
                val mail = android.content.Intent(android.content.Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:$SUPPORT_EMAIL"))
                if (!com.kreativekoala.lullabyhaven.ui.TapFeedback.tryStart(feedbackContext, mail)) {
                    com.kreativekoala.lullabyhaven.ui.TapFeedback.show(feedbackContext, R.string.feedback_no_email, SUPPORT_EMAIL)
                }
            }
        },
        bedtimeOffer = { if (idle) com.kreativekoala.lullabyhaven.bedtime.BedtimeOfferCard(bedtime, it) },
        bedtimeSettings = { com.kreativekoala.lullabyhaven.bedtime.BedtimeSettingsCard(bedtime) },
    )
}

/** Tonight without its view model, so it can be previewed and screenshot-tested. */
@Composable
fun TonightContent(
    mix: MixerState,
    timer: SleepTimerState,
    onStartTimer: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onTogglePlayback: () -> Unit,
    onOpenSounds: () -> Unit,
    onOpenStories: () -> Unit,
    onSendFeedback: () -> Unit,
    bedtimeOffer: @Composable (Modifier) -> Unit = {},
    bedtimeSettings: @Composable () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.tonight_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            stringResource(R.string.tonight_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
        bedtimeOffer(Modifier.padding(top = 16.dp))
        Spacer(Modifier.height(24.dp))

        TimerDial(timer.active, timer.fraction, timer.remainingMs)
        Spacer(Modifier.height(16.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth()
        ) {
            TIMER_CHOICES.forEach { m ->
                FilterChip(
                    selected = timer.active && timer.totalMs == m * 60_000L,
                    onClick = { onStartTimer(m) },
                    label = { Text(stringResource(R.string.timer_minutes, m)) }
                )
            }
        }
        if (timer.active) {
            OutlinedButton(onClick = onCancelTimer, modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.timer_cancel))
            }
        }
        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.tab_sounds), style = MaterialTheme.typography.titleLarge)
                val names = mix.activeKinds.map { stringResource(it.labelRes) }.joinToString(" + ")
                Text(
                    if (names.isEmpty()) stringResource(R.string.sounds_empty) else names,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (mix.activeKinds.isEmpty()) {
                    Button(onClick = onOpenSounds) { Text(stringResource(R.string.sounds_choose)) }
                } else {
                    Button(onClick = onTogglePlayback) {
                        Icon(
                            if (mix.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null
                        )
                        Text(stringResource(if (mix.isPlaying) R.string.action_pause else R.string.action_play), modifier = Modifier.padding(start = 8.dp))
                    }
                    OutlinedButton(onClick = onOpenSounds) { Text(stringResource(R.string.sounds_adjust)) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(
            onClick = onOpenStories,
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.tonight_stories_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.tonight_stories_blurb),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        bedtimeSettings()
        Spacer(Modifier.height(24.dp))
        androidx.compose.material3.TextButton(onClick = onSendFeedback) { Text(stringResource(R.string.feedback_send)) }
        Text(
            stringResource(R.string.app_version_line, com.kreativekoala.lullabyhaven.BuildConfig.VERSION_NAME, com.kreativekoala.lullabyhaven.BuildConfig.VERSION_CODE),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * If a story or sleep timer finished in the last 48 hours, tell RatingKit once Tonight has been in front for a moment.
 * It runs on each visit or return to the app; the ask gate in the Application keeps it to quiet daytime.
 */
@Composable
private fun AskForReviewAfterASession() {
    val activity = LocalContext.current as? Activity
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(1_500)
            RatingKit.askIfPending(activity)
            // Then "Enjoying Lullaby Haven?" (same quiet-daytime gate; stays away if the review flow was requested).
            com.kreativekoala.lullabyhaven.EnjoyPrompt.maybeShow(activity, com.kreativekoala.lullabyhaven.EnjoyPrompt.PLACEMENT_TONIGHT)
        }
    }
}
