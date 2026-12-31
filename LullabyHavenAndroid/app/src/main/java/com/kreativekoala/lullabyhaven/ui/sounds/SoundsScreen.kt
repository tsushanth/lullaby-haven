@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.kreativekoala.lullabyhaven.ui.sounds

import androidx.compose.ui.res.stringResource
import com.kreativekoala.lullabyhaven.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kreativekoala.lullabyhaven.audio.SoundKind
import com.kreativekoala.lullabyhaven.ui.night.NightViewModel

@Composable
fun SoundsScreen(viewModel: NightViewModel = hiltViewModel()) {
    val mix by viewModel.mix.collectAsState()
    com.kreativekoala.lullabyhaven.ui.ShowNotices(viewModel.notices)
    SoundsContent(
        mix = mix,
        onTogglePlayback = viewModel::togglePlayback,
        onToggleSound = viewModel::toggleSound,
        onLevel = viewModel::setLevel,
    )
}

/** The sounds mixer without its view model, so it can be previewed and screenshot-tested. */
@Composable
fun SoundsContent(
    mix: com.kreativekoala.lullabyhaven.audio.MixerState,
    onTogglePlayback: () -> Unit,
    onToggleSound: (SoundKind) -> Unit,
    onLevel: (SoundKind, Float) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.tab_sounds), style = MaterialTheme.typography.headlineLarge)
                Text(
                    stringResource(R.string.sounds_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (mix.activeKinds.isNotEmpty()) {
                FilledIconButton(onClick = onTogglePlayback, modifier = Modifier.size(56.dp)) {
                    Icon(
                        if (mix.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(if (mix.isPlaying) R.string.sounds_pause_cd else R.string.sounds_play_cd)
                    )
                }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(SoundKind.values().toList(), key = { it.name }) { kind ->
                val level = mix.levels[kind]
                SoundCard(
                    kind = kind,
                    level = level,
                    onToggle = { onToggleSound(kind) },
                    onLevel = { onLevel(kind, it) }
                )
            }
        }
    }
}

/** A sound's round pastel orb with its icon (BetterSleep-style sound tiles, our own colours). */
@Composable
fun SoundOrb(kind: SoundKind, size: androidx.compose.ui.unit.Dp = 52.dp, dimmed: Boolean = false) {
    val color = com.kreativekoala.lullabyhaven.ui.theme.soundColor(kind)
    androidx.compose.foundation.layout.Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(color.copy(alpha = if (dimmed) 0.55f else 1f), color.copy(alpha = if (dimmed) 0.3f else 0.75f))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            com.kreativekoala.lullabyhaven.ui.theme.soundIcon(kind),
            contentDescription = null,
            tint = com.kreativekoala.lullabyhaven.ui.theme.OrbInk.copy(alpha = if (dimmed) 0.6f else 0.85f),
            modifier = Modifier.size(size * 0.46f)
        )
    }
}

@Composable
private fun SoundCard(kind: SoundKind, level: Float?, onToggle: () -> Unit, onLevel: (Float) -> Unit) {
    val on = level != null
    val kindLabel = stringResource(kind.labelRes)
    val stateLabel = stringResource(if (on) R.string.sound_on else R.string.sound_off)
    val stateCd = stringResource(R.string.sound_state_cd, kindLabel, stateLabel)
    val volumeCd = stringResource(R.string.sound_volume_cd, kindLabel)
    val orb = com.kreativekoala.lullabyhaven.ui.theme.soundColor(kind)
    Card(
        onClick = onToggle,
        shape = MaterialTheme.shapes.large,
        border = if (on) androidx.compose.foundation.BorderStroke(1.5.dp, orb.copy(alpha = 0.7f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) {
                contentDescription = stateCd
            },
        colors = CardDefaults.cardColors(
            containerColor = if (on) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SoundOrb(kind, dimmed = !on)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(kindLabel, style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(kind.blurbRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    stateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (level != null) {
                Slider(
                    value = level,
                    onValueChange = onLevel,
                    valueRange = 0.05f..1f,
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .semantics { contentDescription = volumeCd }
                )
            }
        }
    }
}
