@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.kreativekoala.lullabyhaven.ui.stories

import androidx.compose.ui.res.stringResource
import com.kreativekoala.lullabyhaven.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.kreativekoala.lullabyhaven.ui.theme.PlayerBottom
import com.kreativekoala.lullabyhaven.ui.theme.PlayerTop
import com.kreativekoala.lullabyhaven.ui.theme.StoryArt
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import com.kreativekoala.lullabyhaven.ui.night.formatCountdown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * Mirrors iOS Views/BedtimeStories/StoryPlayerView.swift.
 *
 * Playback transport is real (Media3/ExoPlayer via [StoryPlayerViewModel]). The audio *source*
 * is real narrated audio fetched from listenai-backend's synchronous TTS endpoint
 * (POST /api/tts, Kokoro self-hosted voice) -- see StoryPlayerViewModel.playStory() and
 * StoryNarrationRepository. If that fetch fails (network, quota, backend down), this screen
 * shows an honest "Narration unavailable" state rather than faking playback.
 */
@Composable
fun StoryPlayerScreen(
    storyId: String,
    onBack: () -> Unit,
    viewModel: StoryPlayerViewModel = hiltViewModel()
) {
    val story = viewModel.story(storyId)
    val playbackState by viewModel.playbackState.collectAsState()
    val narrationState by viewModel.narrationState.collectAsState()
    val timer by viewModel.timerState.collectAsState()

    LaunchedEffect(storyId) {
        viewModel.playStory(storyId)
    }
    // The player is always dark: light status bar icons while it is open, the theme's setting again after.
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(view) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val before = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (before != null) controller?.isAppearanceLightStatusBars = before }
    }

    StoryPlayerContent(
        storyId = storyId,
        story = story,
        playbackState = playbackState,
        narrationState = narrationState,
        timer = timer,
        onBack = onBack,
        onTogglePlayPause = viewModel::togglePlayPause,
        onSeek = viewModel::seekTo,
        onCancelNarration = viewModel::cancelNarration,
        onRetry = { viewModel.playStory(storyId) },
        onStartTimer = viewModel::startTimer,
        onCancelTimer = viewModel::cancelTimer,
    )
}

/** The player without its view model, so it can be previewed and screenshot-tested. */
@Composable
fun StoryPlayerContent(
    storyId: String,
    story: com.kreativekoala.lullabyhaven.domain.model.BedtimeStory?,
    playbackState: com.kreativekoala.lullabyhaven.player.PlaybackState,
    narrationState: NarrationUiState,
    timer: com.kreativekoala.lullabyhaven.audio.SleepTimerState,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onCancelNarration: () -> Unit,
    onRetry: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onCancelTimer: () -> Unit,
) {
    // Always the dim night look: the story is played in a dark room (Lunabi / Hatch players are night-only too).
    com.kreativekoala.lullabyhaven.ui.theme.LullabyNightTheme {
        val scheme = MaterialTheme.colorScheme
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(PlayerTop, PlayerBottom)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Cover art across the top, fading into the night, with the title over its foot.
                Box(Modifier.fillMaxWidth().height(340.dp)) {
                    StoryArt(storyId, Modifier.matchParentSize())
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to PlayerTop))
                    )
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(
                            story?.title ?: stringResource(R.string.story_default_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = scheme.onBackground
                        )
                        story?.let {
                            Text(
                                stringResource(R.string.story_age_duration, stringResource(R.string.story_age_range, it.minAge, it.maxAge), it.estimatedMinutes),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (narrationState.status) {
                        NarrationStatus.LOADING -> {
                            // The first narration can take a while (the voice server wakes up): say so after a few seconds,
                            // and always offer a way out so the screen never looks stuck.
                            var slow by remember(storyId) { mutableStateOf(false) }
                            LaunchedEffect(storyId) {
                                kotlinx.coroutines.delay(NARRATION_SLOW_AFTER_MS)
                                slow = true
                            }
                            CircularProgressIndicator(color = scheme.primary, trackColor = scheme.primary.copy(alpha = 0.15f), modifier = Modifier.padding(top = 20.dp))
                            Text(
                                stringResource(R.string.narration_preparing),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onBackground,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                            if (slow) {
                                Text(
                                    stringResource(R.string.narration_slow),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            OutlinedButton(onClick = onCancelNarration, modifier = Modifier.padding(top = 12.dp)) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        }
                        NarrationStatus.FAILED -> {
                            val failure = narrationState.failure ?: NarrationFailure.OTHER
                            Text(
                                stringResource(narrationFailureText(failure)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 20.dp)
                            )
                            // Every failure but a missing story can be tried again; before this the screen was a dead end.
                            if (failure != NarrationFailure.NOT_FOUND) {
                                OutlinedButton(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) {
                                    Text(stringResource(R.string.action_try_again))
                                }
                            }
                        }
                        NarrationStatus.READY -> {
                            Slider(
                                value = if (playbackState.durationMs > 0) {
                                    playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()
                                } else 0f,
                                onValueChange = { fraction ->
                                    if (playbackState.durationMs > 0) {
                                        onSeek((fraction * playbackState.durationMs).toLong())
                                    }
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = scheme.primary,
                                    activeTrackColor = scheme.primary,
                                    inactiveTrackColor = scheme.onBackground.copy(alpha = 0.15f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(formatCountdown(playbackState.positionMs), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                Text(formatCountdown(playbackState.durationMs), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            }

                            // One big round moon-gold play button.
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(top = 4.dp)) {
                                Box(Modifier.size(104.dp).background(scheme.primary.copy(alpha = 0.12f), CircleShape))
                                FilledIconButton(
                                    onClick = onTogglePlayPause,
                                    modifier = Modifier.size(80.dp)
                                ) {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = stringResource(if (playbackState.isPlaying) R.string.action_pause else R.string.action_play),
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                            }
                            Text(
                                if (timer.active) stringResource(R.string.timer_remaining, formatCountdown(timer.remainingMs)) else stringResource(R.string.timer_dial_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                listOf(15, 30, 45).forEach { m ->
                                    FilterChip(
                                        selected = timer.active && timer.totalMs == m * 60_000L,
                                        onClick = { onStartTimer(m) },
                                        label = { Text(stringResource(R.string.timer_minutes, m)) },
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = scheme.primary,
                                            selectedLabelColor = scheme.onPrimary,
                                            labelColor = scheme.onBackground,
                                        ),
                                    )
                                }
                                if (timer.active) {
                                    TextButton(onClick = onCancelTimer) { Text(stringResource(R.string.timer_off)) }
                                }
                            }
                        }
                    }

                    // The story itself, in a soft reading card (parents read along or read it aloud).
                    story?.let {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp, bottom = 32.dp)
                                .background(scheme.surface.copy(alpha = 0.55f), MaterialTheme.shapes.large)
                                .padding(20.dp)
                        ) {
                            Text(it.summary, style = MaterialTheme.typography.titleMedium, color = scheme.primary)
                            Text(
                                it.body,
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onBackground.copy(alpha = 0.9f),
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                }
            }
            // Back, floating over the art.
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(8.dp)
                    .background(Color(0x55121A3D), CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_cd), tint = Color.White)
            }
        }
    }
}

/** After this long on "Preparing narration..." the screen explains that the first one can take a while. */
internal const val NARRATION_SLOW_AFTER_MS = 6_000L

/** What the person is told for each narration failure: what happened and what to do next. */
internal fun narrationFailureText(failure: NarrationFailure): Int = when (failure) {
    NarrationFailure.OFFLINE -> R.string.narration_offline
    NarrationFailure.DAILY_LIMIT -> R.string.narration_limit
    NarrationFailure.BUSY -> R.string.narration_busy
    NarrationFailure.NOT_FOUND -> R.string.story_not_found
    NarrationFailure.PLAYBACK -> R.string.narration_playback_failed
    NarrationFailure.CANCELLED -> R.string.narration_cancelled
    NarrationFailure.OTHER -> R.string.narration_unavailable
}
