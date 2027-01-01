package com.kreativekoala.lullabyhaven.ui.stories

import com.kreativekoala.lullabyhaven.feedback.Trail
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kreativekoala.lullabyhaven.audio.SleepTimer
import com.kreativekoala.lullabyhaven.audio.SleepTimerState
import com.kreativekoala.lullabyhaven.data.repository.StoryNarrationRepository
import com.kreativekoala.lullabyhaven.data.repository.StoryRepository
import com.kreativekoala.lullabyhaven.domain.model.BedtimeStory
import com.kreativekoala.lullabyhaven.player.PlaybackState
import com.kreativekoala.lullabyhaven.player.PlayerManager
import com.kreativekoala.ratingkit.RatingKit
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StoriesUiState(
    val stories: List<BedtimeStory> = emptyList(),
    val favoriteIds: Set<String> = emptySet()
)

@HiltViewModel
class StoriesViewModel @Inject constructor(
    private val storyRepository: StoryRepository
) : ViewModel() {

    val uiState: StateFlow<StoriesUiState> = storyRepository.observeFavoriteIds()
        .combine(MutableStateFlow(storyRepository.allStories())) { favIds, stories ->
            StoriesUiState(stories = stories, favoriteIds = favIds.toSet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoriesUiState())

    fun toggleFavorite(storyId: String, isFavorite: Boolean) {
        viewModelScope.launch { storyRepository.toggleFavorite(storyId, isFavorite) }
    }
}

enum class NarrationStatus { LOADING, READY, FAILED }

/** Why narration failed, so the screen can say what happened and what to do next. */
/** CANCELLED: the person stopped a slow first narration; Try again starts it again. */
enum class NarrationFailure { OFFLINE, DAILY_LIMIT, BUSY, NOT_FOUND, PLAYBACK, CANCELLED, OTHER }

data class NarrationUiState(
    val status: NarrationStatus = NarrationStatus.LOADING,
    val errorMessage: String? = null,
    val failure: NarrationFailure? = null
)

/** Maps a narration error to what the person is told. */
internal fun narrationFailureOf(e: Throwable): NarrationFailure = when (e) {
    is com.kreativekoala.lullabyhaven.data.NarrationLimitException -> NarrationFailure.DAILY_LIMIT
    is com.kreativekoala.lullabyhaven.data.NarrationBackoffException -> NarrationFailure.BUSY
    // A read timeout means the service answered too slowly (a cold voice server), not that the phone is offline.
    is java.net.SocketTimeoutException -> NarrationFailure.BUSY
    is java.net.UnknownHostException, is java.net.ConnectException,
    is javax.net.ssl.SSLException, is java.io.InterruptedIOException -> NarrationFailure.OFFLINE
    is java.io.IOException -> NarrationFailure.OFFLINE
    else -> if (e.message?.contains("HTTP 429") == true || e.message?.contains("HTTP 503") == true) NarrationFailure.BUSY
    else NarrationFailure.OTHER
}

@HiltViewModel
class StoryPlayerViewModel @Inject constructor(
    private val storyRepository: StoryRepository,
    private val narrationRepository: StoryNarrationRepository,
    private val playerManager: PlayerManager,
    private val sleepTimer: SleepTimer
) : ViewModel() {

    val timerState: StateFlow<SleepTimerState> = sleepTimer.state
    fun startTimer(minutes: Int) = sleepTimer.start(minutes * 60_000L)
    fun cancelTimer() = sleepTimer.cancel()

    fun story(storyId: String): BedtimeStory? = storyRepository.story(storyId)

    val playbackState: StateFlow<PlaybackState> = playerManager.state

    private val _narrationState = MutableStateFlow(NarrationUiState())
    val narrationState: StateFlow<NarrationUiState> = _narrationState.asStateFlow()

    /**
     * Fetches real narrated audio from listenai-backend's synchronous TTS endpoint
     * (POST /api/tts, Kokoro self-hosted voice) and hands the resulting local file to
     * [PlayerManager]. On failure (network, quota, backend down, etc.) this surfaces an
     * honest "narration unavailable" state rather than faking success -- it does NOT fall
     * back to a placeholder tone.
     */
    private var shownStoryId: String? = null
    private var narrationJob: kotlinx.coroutines.Job? = null

    fun playStory(storyId: String) {
        shownStoryId = storyId
        val story = storyRepository.story(storyId) ?: run {
            com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track(com.kreativekoala.lullabyhaven.feedback.FeatureOutcomes.STORY_LOAD_FAILED)
            Trail.failed(Trail.STORY_LOAD, 0, Trail.code(NarrationFailure.NOT_FOUND))
            _narrationState.value = NarrationUiState(NarrationStatus.FAILED, "Story not found", NarrationFailure.NOT_FOUND)
            return
        }

        _narrationState.value = NarrationUiState(NarrationStatus.LOADING)

        narrationJob?.cancel() // a second tap restarts, never runs two downloads
        narrationJob = viewModelScope.launch {
            val startedAt = android.os.SystemClock.elapsedRealtime()
            narrationRepository.narrationFor(storyId, story.body)
                .onSuccess { file ->
                    Trail.ok(Trail.STORY_LOAD, android.os.SystemClock.elapsedRealtime() - startedAt)
                    _narrationState.value = NarrationUiState(NarrationStatus.READY)
                    playerManager.play(storyId, file.toURI().toString(), story.title)
                }
                .onFailure { e ->
                    // Failure counts: narration did not load (network, quota, backend down). No error text is sent.
                    com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track(com.kreativekoala.lullabyhaven.feedback.FeatureOutcomes.STORY_LOAD_FAILED)
                    RatingKit.reportError()
                    Trail.failed(Trail.STORY_LOAD, android.os.SystemClock.elapsedRealtime() - startedAt, Trail.code(narrationFailureOf(e)))
                    _narrationState.value = NarrationUiState(
                        NarrationStatus.FAILED,
                        e.message ?: "Narration is unavailable right now",
                        narrationFailureOf(e)
                    )
                }
        }
    }

    init {
        // The file loaded but would not play (damaged download): drop it and say so, instead of a Play button that does nothing.
        viewModelScope.launch {
            playerManager.state.collect { s ->
                val failed = s.failedStoryId ?: return@collect
                if (failed == shownStoryId && _narrationState.value.status == NarrationStatus.READY) {
                    narrationRepository.discard(failed)
                    _narrationState.value = NarrationUiState(NarrationStatus.FAILED, "Playback failed", NarrationFailure.PLAYBACK)
                }
            }
        }
    }

    /**
     * Stops a narration that is still being prepared (the first one can take up to a minute while the voice server
     * wakes up). The story text stays on screen; Try again starts it again.
     */
    fun cancelNarration() {
        if (_narrationState.value.status != NarrationStatus.LOADING) return
        narrationJob?.cancel()
        narrationJob = null
        _narrationState.value = NarrationUiState(NarrationStatus.FAILED, "Cancelled", NarrationFailure.CANCELLED)
    }

    fun togglePlayPause() = playerManager.togglePlayPause()

    fun seekTo(positionMs: Long) = playerManager.seekTo(positionMs)

    override fun onCleared() {
        super.onCleared()
        playerManager.stop()
    }
}
