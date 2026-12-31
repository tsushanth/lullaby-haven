@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.kreativekoala.lullabyhaven.ui.stories

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.kreativekoala.lullabyhaven.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.kreativekoala.lullabyhaven.ui.theme.StoryArt
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp)
        )
        // Story text and narration are English only; say so in any other language.
        if (LocalConfiguration.current.locales[0].language != "en") {
            Text(
                stringResource(R.string.stories_english_only),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp)
            )
        }
        // Two columns of tall illustrated covers (Lunabi / Moshi style tiles, our own art).
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            contentPadding = PaddingValues(20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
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
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick, role = Role.Button)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.86f)
                .clip(MaterialTheme.shapes.large)
        ) {
            StoryArt(story.id, Modifier.matchParentSize())
            // Minutes on the art, heart in the corner (always reachable, whatever the title length).
            Text(
                stringResource(R.string.timer_minutes, story.estimatedMinutes),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(Color(0x66141A3C), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(40.dp)
                    .background(Color(0x55141A3C), CircleShape)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add),
                    tint = if (isFavorite) Color(0xFFFFB3A8) else Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            story.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 10.dp, start = 2.dp, end = 2.dp)
        )
        Text(
            story.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp)
        )
        Text(
            stringResource(R.string.story_age_range, story.minAge, story.maxAge),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp, bottom = 4.dp)
        )
    }
}
