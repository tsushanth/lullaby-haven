package com.kreativekoala.lullabyhaven.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.kreativekoala.lullabyhaven.audio.MixerState
import com.kreativekoala.lullabyhaven.audio.SleepTimerState
import com.kreativekoala.lullabyhaven.audio.SoundKind
import com.kreativekoala.lullabyhaven.bedtime.BedtimeSettingsCard
import com.kreativekoala.lullabyhaven.bedtime.rememberBedtimeUiState
import com.kreativekoala.lullabyhaven.domain.model.BedtimeStory
import com.kreativekoala.lullabyhaven.player.PlaybackState
import com.kreativekoala.lullabyhaven.ui.navigation.LullabyBottomBar
import com.kreativekoala.lullabyhaven.ui.navigation.Routes
import com.kreativekoala.lullabyhaven.ui.night.TonightContent
import com.kreativekoala.lullabyhaven.ui.sounds.SoundsContent
import com.kreativekoala.lullabyhaven.ui.stories.BedtimeStoriesContent
import com.kreativekoala.lullabyhaven.ui.stories.NarrationStatus
import com.kreativekoala.lullabyhaven.ui.stories.NarrationUiState
import com.kreativekoala.lullabyhaven.ui.stories.StoryPlayerContent
import com.kreativekoala.lullabyhaven.ui.theme.LullabyHavenTheme
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the main screens in the light and the dark theme on the JVM (Robolectric native graphics, no phone) and
 * writes PNGs to $LH_SCREENSHOT_DIR (default app/build/screenshots). Each test also fails if its screen cannot draw.
 * Run: ./gradlew :app:testDebugUnitTest --tests '*ScreenshotTest*'
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    // The release variant has no ui-test-manifest (debug only), so register the host activity before the rule starts it.
    @get:Rule val rules: org.junit.rules.RuleChain = org.junit.rules.RuleChain
        .outerRule(object : org.junit.rules.ExternalResource() {
            override fun before() {
                val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<Application>()
                org.robolectric.Shadows.shadowOf(app.packageManager)
                    .addActivityIfNotPresent(android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java))
            }
        })
        .around(compose)

    private val stories = BedtimeStory.allStories
    private val mix = MixerState(levels = mapOf(SoundKind.RAIN to 0.6f, SoundKind.MUSIC_BOX to 0.4f), paused = false)
    private val timer = SleepTimerState(active = true, totalMs = 30 * 60_000L, remainingMs = 18 * 60_000L + 42_000L)

    @Test fun tonight() = both("tonight") {
        Tab(Routes.HOME) {
            TonightContent(
                mix = mix, timer = timer, onStartTimer = {}, onCancelTimer = {}, onTogglePlayback = {},
                onOpenSounds = {}, onOpenStories = {}, onSendFeedback = {},
                bedtimeSettings = { BedtimeSettingsCard(rememberBedtimeUiState()) },
            )
        }
    }

    @Test fun tonightIdle() = both("tonight_idle") {
        Tab(Routes.HOME) {
            TonightContent(
                mix = MixerState(), timer = SleepTimerState(), onStartTimer = {}, onCancelTimer = {}, onTogglePlayback = {},
                onOpenSounds = {}, onOpenStories = {}, onSendFeedback = {},
            )
        }
    }

    @Test fun sounds() = both("sounds") {
        Tab(Routes.SOUNDS) { SoundsContent(mix = mix, onTogglePlayback = {}, onToggleSound = {}, onLevel = { _, _ -> }) }
    }

    @Test fun stories() = both("stories") {
        Tab(Routes.STORIES) {
            BedtimeStoriesContent(stories = stories, favoriteIds = setOf(stories[2].id), onStoryClick = {}, onToggleFavorite = {})
        }
    }

    @Test fun player() = both("player") {
        val s = stories[3]
        StoryPlayerContent(
            storyId = s.id, story = s,
            playbackState = PlaybackState(isPlaying = true, currentStoryId = s.id, positionMs = 95_000L, durationMs = 330_000L),
            narrationState = NarrationUiState(NarrationStatus.READY), timer = timer,
            onBack = {}, onTogglePlayPause = {}, onSeek = {}, onCancelNarration = {}, onRetry = {}, onStartTimer = {}, onCancelTimer = {},
        )
    }

    @Test fun playerLoading() = both("player_loading") {
        val s = stories[0]
        StoryPlayerContent(
            storyId = s.id, story = s, playbackState = PlaybackState(), narrationState = NarrationUiState(NarrationStatus.LOADING),
            timer = SleepTimerState(), onBack = {}, onTogglePlayPause = {}, onSeek = {}, onCancelNarration = {}, onRetry = {},
            onStartTimer = {}, onCancelTimer = {},
        )
    }

    @Composable
    private fun Tab(route: String, content: @Composable () -> Unit) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) { content() }
            LullabyBottomBar(current = route, onSelect = {})
        }
    }

    private fun both(name: String, content: @Composable () -> Unit) {
        var dark by androidx.compose.runtime.mutableStateOf(false)
        compose.setContent {
            LullabyHavenTheme(darkTheme = dark) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
            }
        }
        save("${name}_light")
        dark = true
        compose.waitForIdle()
        save("${name}_dark")
    }

    private fun save(name: String) {
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        // Draw the window's view directly (captureToImage waits for a redraw that Robolectric never reports).
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        val dir = File(System.getenv("LH_SCREENSHOT_DIR") ?: "build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
