package com.kreativekoala.lullabyhaven.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DuskColors = lightColorScheme(
    primary = Lavender,
    onPrimary = Color.White,
    primaryContainer = LavenderSoft,
    onPrimaryContainer = DuskInk,
    secondary = DuskPeach,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBE3DA),
    onSecondaryContainer = DuskInk,
    tertiary = DuskMint,
    background = DuskBackground,
    onBackground = DuskInk,
    surface = DuskSurface,
    onSurface = DuskInk,
    surfaceVariant = DuskSurfaceVariant,
    onSurfaceVariant = DuskInkSoft,
    surfaceContainer = DuskSurface,
    surfaceContainerLow = DuskSurface,
    surfaceContainerHigh = DuskSurfaceVariant,
    outline = DuskOutline,
    outlineVariant = DuskOutline,
    error = Color(0xFFB4473B),
)

private val NightColors = darkColorScheme(
    primary = MoonGold,
    onPrimary = Color(0xFF3A2806),
    primaryContainer = Color(0xFF4A4378),
    onPrimaryContainer = NightText,
    secondary = Peach,
    onSecondary = Color(0xFF3A1D18),
    secondaryContainer = Color(0xFF4B3F6E),
    onSecondaryContainer = NightText,
    tertiary = Mint,
    background = NightBackground,
    onBackground = NightText,
    surface = NightSurface,
    onSurface = NightText,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = NightTextSoft,
    surfaceContainer = NightSurface,
    surfaceContainerLow = NightSurface,
    surfaceContainerHigh = NightSurfaceHigh,
    outline = NightOutline,
    outlineVariant = NightOutline,
    error = Color(0xFFFFB4A6),
)

/** Colours for the painted sky (Tonight header, story covers) that the Material scheme has no slot for. */
@Immutable
data class CozyColors(
    val skyTop: Color,
    val skyBottom: Color,
    val onSky: Color,
    val onSkySoft: Color,
    val moon: Color,
    val star: Color,
    val isNight: Boolean,
)

private val DuskCozy = CozyColors(DuskSkyTop, DuskSkyBottom, DuskInk, DuskInkSoft, DuskMoon, Color.White, isNight = false)
private val NightCozy = CozyColors(NightSkyTop, NightSkyBottom, NightText, NightTextSoft, MoonGold, StarLight, isNight = true)

val LocalCozyColors = staticCompositionLocalOf { NightCozy }

val LullabyHavenShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun LullabyHavenTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalCozyColors provides if (darkTheme) NightCozy else DuskCozy) {
        MaterialTheme(
            colorScheme = if (darkTheme) NightColors else DuskColors,
            typography = LullabyHavenTypography,
            shapes = LullabyHavenShapes,
            content = content
        )
    }
}

/** The story player is listened to in a dark room: always the dim night look, whatever the phone's setting. */
@Composable
fun LullabyNightTheme(content: @Composable () -> Unit) = LullabyHavenTheme(darkTheme = true, content = content)
