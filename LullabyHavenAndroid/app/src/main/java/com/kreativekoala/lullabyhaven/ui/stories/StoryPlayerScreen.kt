@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.kreativekoala.lullabyhaven.ui.stories

import androidx.compose.ui.res.stringResource
import com.kreativekoala.lullabyhaven.R
import androidx.compose.foundation.layout.Column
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(story?.title ?: stringResource(R.string.story_default_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            story?.let {
                Text(it.summary, style = MaterialTheme.typography.bodyMedium)
                Text(
                    it.body,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }

            when (narrationState.status) {
                NarrationStatus.LOADING -> {
                    // The first narration can take a while (the voice server wakes up): say so after a few seconds,
                    // and always offer a way out so the screen never looks stuck.
                    var slow by remember(storyId) { mutableStateOf(false) }
                    LaunchedEffect(storyId) {
                        kotlinx.coroutines.delay(NARRATION_SLOW_AFTER_MS)
                        slow = true
                    }
                    CircularProgressIndicator(modifier = Modifier.padding(top = 24.dp))
                    Text(
                        stringResource(R.string.narration_preparing),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    if (slow) {
                        Text(
                            stringResource(R.string.narration_slow),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 24.dp)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                    )

                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .size(72.dp)
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(if (playbackState.isPlaying) R.string.action_pause else R.string.action_play),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Text(
                        if (timer.active) stringResource(R.string.timer_remaining, formatCountdown(timer.remainingMs)) else stringResource(R.string.timer_dial_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        listOf(15, 30, 45).forEach { m ->
                            FilterChip(
                                selected = timer.active && timer.totalMs == m * 60_000L,
                                onClick = { onStartTimer(m) },
                                label = { Text(stringResource(R.string.timer_minutes, m)) }
                            )
                        }
                        if (timer.active) {
                            OutlinedButton(onClick = onCancelTimer) { Text(stringResource(R.string.timer_off)) }
                        }
                    }
                }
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
