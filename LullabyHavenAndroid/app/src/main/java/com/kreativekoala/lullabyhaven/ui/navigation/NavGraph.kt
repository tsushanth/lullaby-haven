package com.kreativekoala.lullabyhaven.ui.navigation

import androidx.compose.ui.res.stringResource
import com.kreativekoala.lullabyhaven.R
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kreativekoala.lullabyhaven.ui.night.TonightScreen
import com.kreativekoala.lullabyhaven.ui.sounds.SoundsScreen
import com.kreativekoala.lullabyhaven.ui.stories.BedtimeStoriesScreen
import com.kreativekoala.lullabyhaven.ui.stories.StoryPlayerScreen

private data class Tab(val route: String, @StringRes val labelRes: Int, val icon: ImageVector)

private val TABS = listOf(
    Tab(Routes.HOME, R.string.tab_tonight, Icons.Filled.NightsStay),
    Tab(Routes.SOUNDS, R.string.tab_sounds, Icons.Filled.GraphicEq),
    Tab(Routes.STORIES, R.string.tab_stories, Icons.Filled.AutoStories)
)

/**
 * My Voice / voice-cloning routes are intentionally NOT registered (backend wiring is a stub;
 * shipping a reachable flow that leads nowhere would be misleading). The paywall route is also
 * not registered -- billing is skipped for the initial launch.
 */
@Composable
fun LullabyHavenNavGraph(
    navController: NavHostController = rememberNavController(),
    pendingStoryId: String? = null,
    onPendingStoryOpened: () -> Unit = {},
) {
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val showBar = current in TABS.map { it.route }
    // A tap on the bedtime notice for a story: open its player (which starts playing) once the graph is ready.
    androidx.compose.runtime.LaunchedEffect(pendingStoryId, backStack != null) {
        if (pendingStoryId != null && backStack != null) {
            navController.navigate(Routes.storyPlayer(pendingStoryId)) { launchSingleTop = true }
            onPendingStoryOpened()
        }
    }
    // Feature counter: which screen is opened (route name only, e.g. "story_player"; never the story id).
    androidx.compose.runtime.LaunchedEffect(current) {
        current?.let { com.kreativekoala.lullabyhaven.feedback.FeatureEvents.track("screen_" + it.substringBefore('/')) }
    }

    fun goTab(route: String) = navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) LullabyBottomBar(current = current, onSelect = ::goTab)
        }
    ) { inner ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(inner)
        ) {
            composable(Routes.HOME) {
                // Tonight draws its sky under the status bar and pads its own content.
                TonightScreen(
                    onOpenSounds = { goTab(Routes.SOUNDS) },
                    onOpenStories = { goTab(Routes.STORIES) }
                )
            }
            composable(Routes.SOUNDS) { Box(Modifier.statusBarsPadding()) { SoundsScreen() } }
            composable(Routes.STORIES) {
                Box(Modifier.statusBarsPadding()) {
                    BedtimeStoriesScreen(
                        onStoryClick = { storyId -> navController.navigate(Routes.storyPlayer(storyId)) }
                    )
                }
            }
            composable(
                route = Routes.STORY_PLAYER,
                arguments = listOf(navArgument("storyId") { type = NavType.StringType })
            ) { entry ->
                val storyId = entry.arguments?.getString("storyId").orEmpty()
                StoryPlayerScreen(storyId = storyId, onBack = { navController.popBackStack() })
            }
        }
    }
}

/** The three-tab bar (Tonight, Sounds, Stories); public so screenshot tests can draw it under a tab. */
@Composable
fun LullabyBottomBar(current: String?, onSelect: (String) -> Unit) {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    NavigationBar(
        containerColor = scheme.surface,
        tonalElevation = 0.dp,
        modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
    ) {
        TABS.forEach { tab ->
            NavigationBarItem(
                selected = current == tab.route,
                onClick = { onSelect(tab.route) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.labelRes), style = androidx.compose.material3.MaterialTheme.typography.labelMedium) },
                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                    selectedIconColor = scheme.primary,
                    selectedTextColor = scheme.primary,
                    indicatorColor = scheme.primary.copy(alpha = 0.16f),
                    unselectedIconColor = scheme.onSurfaceVariant,
                    unselectedTextColor = scheme.onSurfaceVariant,
                )
            )
        }
    }
}
