@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.kreativekoala.lullabyhaven.ui.stories

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.kreativekoala.lullabyhaven.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kreativekoala.lullabyhaven.domain.model.BedtimeStory

@Composable
fun BedtimeStoriesScreen(
    onStoryClick: (String) -> Unit,
    viewModel: StoriesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    BedtimeStoriesContent(
        stories = uiState.stories,
        favoriteIds = uiState.favoriteIds,
        onStoryClick = onStoryClick,
        onToggleFavorite = { id -> viewModel.toggleFavorite(id, !uiState.favoriteIds.contains(id)) },
    )
}

/** The story list without its view model, so it can be previewed and screenshot-tested. */
@Composable
fun BedtimeStoriesContent(
    stories: List<BedtimeStory>,
    favoriteIds: Set<String>,
    onStoryClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.stories_title),
            style = androidx.compose.material3.MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp)
        )
        // Story text and narration are English only; say so in any other language.
        if (LocalConfiguration.current.locales[0].language != "en") {
            Text(
                stringResource(R.string.stories_english_only),
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp)
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(stories, key = { it.id }) { story ->
                StoryCard(
                    story = story,
                    isFavorite = favoriteIds.contains(story.id),
                    onClick = { onStoryClick(story.id) },
                    onToggleFavorite = { onToggleFavorite(story.id) }
                )
            }
        }
    }
}

@Composable
private fun StoryCard(
    story: BedtimeStory,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.padding(end = 8.dp)) {
                Text(story.title, style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
                Text(story.summary, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(
                        R.string.story_age_duration,
                        stringResource(R.string.story_age_range, story.minAge, story.maxAge),
                        story.estimatedMinutes
                    ),
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add)
                )
            }
        }
    }
}
