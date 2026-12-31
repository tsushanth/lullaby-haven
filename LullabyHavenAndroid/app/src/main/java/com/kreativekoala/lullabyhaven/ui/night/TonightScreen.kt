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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
    val cozy = com.kreativekoala.lullabyhaven.ui.theme.LocalCozyColors.current
    val bg = MaterialTheme.colorScheme.background
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Painted sky header: moon, stars and a cloud band melting into the page (dusk pastels by day, navy by night).
        Box(Modifier.fillMaxWidth()) {
            com.kreativekoala.lullabyhaven.ui.theme.CozySky(Modifier.matchParentSize(), cozy, cloud = bg)
            Column(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    stringResource(R.string.tonight_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = cozy.onSky,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    stringResource(R.string.tonight_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cozy.onSkySoft,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                )
                Spacer(Modifier.height(20.dp))
                TimerDial(timer.active, timer.fraction, timer.remainingMs)
                Spacer(Modifier.height(18.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TIMER_CHOICES.forEach { m ->
                        TimerPill(
                            label = stringResource(R.string.timer_minutes, m),
                            selected = timer.active && timer.totalMs == m * 60_000L,
                            onClick = { onStartTimer(m) },
                        )
                    }
                }
                if (timer.active) {
                    androidx.compose.material3.TextButton(onClick = onCancelTimer, modifier = Modifier.padding(top = 4.dp)) {
                        Text(stringResource(R.string.timer_cancel), color = cozy.onSky)
                    }
                }
            }
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            bedtimeOffer(Modifier.padding(bottom = 12.dp))
            // Sounds card: the chosen sounds as little coloured orbs, then Play/Pause.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.tab_sounds), style = MaterialTheme.typography.titleLarge)
                    val active = mix.activeKinds.toList()
                    if (active.isEmpty()) {
                        Text(
                            stringResource(R.string.sounds_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        androidx.compose.foundation.layout.Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            active.take(4).forEach { kind ->
                                com.kreativekoala.lullabyhaven.ui.sounds.SoundOrb(kind, size = 36.dp)
                            }
                            Text(
                                active.map { stringResource(it.labelRes) }.joinToString(" + "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (active.isEmpty()) {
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
            }
            Spacer(Modifier.height(14.dp))
            // Stories card: three little covers as a peek into the library.
            Card(
                onClick = onOpenStories,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                androidx.compose.foundation.layout.Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(stringResource(R.string.tonight_stories_title), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(R.string.tonight_stories_blurb),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(Modifier.size(width = 104.dp, height = 72.dp)) {
                        listOf("story_sleepy_train", "story_owl_lighthouse", "story_sunflower_moon").forEachIndexed { i, id ->
                            com.kreativekoala.lullabyhaven.ui.theme.StoryArt(
                                id,
                                Modifier
                                    .padding(start = (i * 22).dp, top = ((2 - i) * 4).dp)
                                    .size(width = 56.dp, height = 64.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            bedtimeSettings()
            Spacer(Modifier.height(20.dp))
            androidx.compose.material3.TextButton(onClick = onSendFeedback, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.feedback_send))
            }
            Text(
                stringResource(R.string.app_version_line, com.kreativekoala.lullabyhaven.BuildConfig.VERSION_NAME, com.kreativekoala.lullabyhaven.BuildConfig.VERSION_CODE),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 24.dp)
            )
        }
    }
}

/** A sleep-timer length on the sky: a soft translucent pill, filled when it is the running timer. */
@Composable
private fun TimerPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val cozy = com.kreativekoala.lullabyhaven.ui.theme.LocalCozyColors.current
    val fill = when { selected -> MaterialTheme.colorScheme.primary; cozy.isNight -> cozy.onSky.copy(alpha = 0.10f); else -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f) }
    val ink = if (selected) MaterialTheme.colorScheme.onPrimary else cozy.onSky
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.CircleShape,
        color = fill,
        border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, cozy.onSky.copy(alpha = 0.22f)),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .semantics { this.selected = selected }
    ) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = ink)
        }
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
