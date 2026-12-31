package com.kreativekoala.lullabyhaven.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import com.kreativekoala.lullabyhaven.audio.SoundKind
import kotlin.random.Random

// Original artwork, drawn in code (no image assets): a soft sky with a crescent moon, a few stars and a cloud
// band, plus one simple motif per story. Inspired by the painted dusk skies of Hatch and Lunabi, none of it copied.

/** Draws a crescent moon centred at [c] with radius [r]. */
fun DrawScope.crescent(c: Offset, r: Float, color: Color, glow: Boolean = true) {
    if (glow) drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent), c, r * 2.4f), r * 2.4f, c)
    val full = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    val bite = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(c.x + r * 0.55f, c.y - r * 0.35f), r * 0.92f)) }
    drawPath(Path.combine(PathOperation.Difference, full, bite), color)
}

/** A small four-point twinkle star. */
fun DrawScope.twinkle(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticTo(c.x, c.y, c.x + r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y + r)
        quadraticTo(c.x, c.y, c.x - r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y - r)
        close()
    }
    drawPath(p, color)
}

/** Deterministic scatter of dots and a few twinkles over the top part of the canvas. */
fun DrawScope.stars(seed: Int, color: Color, count: Int = 22, maxY: Float = 0.7f) {
    val rnd = Random(seed)
    repeat(count) { i ->
        val c = Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height * maxY)
        val unit = size.minDimension / 100f
        if (i % 6 == 0) twinkle(c, unit * (1.6f + rnd.nextFloat() * 1.2f), color.copy(alpha = 0.85f))
        else drawCircle(color.copy(alpha = 0.3f + rnd.nextFloat() * 0.45f), unit * (0.3f + rnd.nextFloat() * 0.45f), c)
    }
}

/** A soft band of overlapping cloud puffs along the bottom edge. */
fun DrawScope.cloudBand(color: Color, heightFraction: Float = 0.16f) {
    val h = size.height * heightFraction
    val base = size.height
    val n = 6
    for (i in 0..n) {
        val x = size.width * i / n
        val r = h * (if (i % 2 == 0) 1.15f else 0.85f)
        drawCircle(color, r, Offset(x, base - h * 0.25f))
    }
    drawRect(color, Offset(0f, base - h * 0.3f), Size(size.width, h * 0.3f))
}

/** The Tonight header sky: dusk pastels in the light theme, warm navy in the dark theme. */
@Composable
fun CozySky(modifier: Modifier, colors: CozyColors, cloud: Color, seed: Int = 7) {
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(colors.skyTop, colors.skyBottom)))
        stars(seed, colors.star, count = 26, maxY = 0.6f)
        val r = size.minDimension * 0.06f
        crescent(Offset(size.width * 0.86f, size.height * 0.075f), r, colors.moon)
        cloudBand(cloud.copy(alpha = 0.55f), 0.09f)
        cloudBand(cloud, 0.055f)
    }
}

/** Colours for a story's cover: sky top, sky bottom, motif accent. */
private data class Cover(val top: Color, val bottom: Color, val accent: Color)

private val COVERS = mapOf(
    "story_sunflower_moon" to Cover(Color(0xFF2D3F86), Color(0xFF6C7FC9), Color(0xFFFFC94D)),
    "story_mira_rocket" to Cover(Color(0xFF2B2A6E), Color(0xFF8A6FC4), Color(0xFFF4A9A0)),
    "story_quiet_dragon" to Cover(Color(0xFF243466), Color(0xFF4F7FA6), Color(0xFF8FD9C8)),
    "story_owl_lighthouse" to Cover(Color(0xFF1C2E5C), Color(0xFF3F6C9E), Color(0xFFFFE3A3)),
    "story_blanket_factory" to Cover(Color(0xFF3A3478), Color(0xFFB693C9), Color(0xFFFFD1B8)),
    "story_sleepy_train" to Cover(Color(0xFF1F2A5E), Color(0xFF5A63A8), Color(0xFFFFB86B)),
)
private val DEFAULT_COVER = Cover(NightSkyTop, NightSkyBottom, MoonGold)

/** A story's cover: its own sky and motif. Unknown stories get a plain moonlit sky. */
@Composable
fun StoryArt(storyId: String, modifier: Modifier) {
    val cover = COVERS[storyId] ?: DEFAULT_COVER
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(cover.top, cover.bottom)))
        stars(storyId.hashCode(), StarLight, count = 16, maxY = 0.55f)
        val u = size.minDimension
        when (storyId) {
            "story_sunflower_moon" -> sunflower(cover, u)
            "story_mira_rocket" -> rocket(cover, u)
            "story_quiet_dragon" -> dragon(cover, u)
            "story_owl_lighthouse" -> lighthouse(cover, u)
            "story_blanket_factory" -> blankets(cover, u)
            "story_sleepy_train" -> train(cover, u)
            else -> crescent(Offset(size.width * 0.7f, size.height * 0.3f), u * 0.12f, MoonGold)
        }
    }
}

private fun DrawScope.hills(color: Color, y: Float) {
    val p = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, size.height * y)
        cubicTo(size.width * 0.3f, size.height * (y - 0.08f), size.width * 0.55f, size.height * (y + 0.06f), size.width, size.height * (y - 0.04f))
        lineTo(size.width, size.height)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.sunflower(c: Cover, u: Float) {
    crescent(Offset(size.width * 0.7f, size.height * 0.3f), u * 0.09f, MoonGold)
    hills(Color(0xFF2F5A62), 0.82f)
    val head = Offset(size.width * 0.38f, size.height * 0.5f)
    drawLine(Color(0xFF6FBF8A), head, Offset(head.x + u * 0.02f, size.height * 0.86f), strokeWidth = u * 0.035f)
    drawOval(Color(0xFF6FBF8A), Offset(head.x + u * 0.02f, size.height * 0.68f), Size(u * 0.16f, u * 0.07f))
    for (i in 0 until 12) {
        val a = Math.toRadians(i * 30.0)
        val pc = Offset(head.x + (u * 0.1f * kotlin.math.cos(a)).toFloat(), head.y + (u * 0.1f * kotlin.math.sin(a)).toFloat())
        drawCircle(c.accent, u * 0.055f, pc)
    }
    drawCircle(Color(0xFF8A5A3B), u * 0.075f, head)
    drawCircle(Color(0xFF6B4430), u * 0.045f, head)
}

private fun DrawScope.rocket(c: Cover, u: Float) {
    crescent(Offset(size.width * 0.25f, size.height * 0.22f), u * 0.09f, MoonGold)
    cloudBand(Color.White.copy(alpha = 0.22f), 0.14f)
    val cx = size.width * 0.6f
    val top = size.height * 0.28f
    val body = Path().apply {
        moveTo(cx, top)
        cubicTo(cx + u * 0.12f, top + u * 0.12f, cx + u * 0.1f, top + u * 0.36f, cx + u * 0.07f, top + u * 0.42f)
        lineTo(cx - u * 0.07f, top + u * 0.42f)
        cubicTo(cx - u * 0.1f, top + u * 0.36f, cx - u * 0.12f, top + u * 0.12f, cx, top)
        close()
    }
    drawPath(body, Color(0xFFFFF6EA))
    drawPath(Path().apply {
        moveTo(cx - u * 0.08f, top + u * 0.3f); lineTo(cx - u * 0.17f, top + u * 0.46f); lineTo(cx - u * 0.06f, top + u * 0.42f); close()
    }, c.accent)
    drawPath(Path().apply {
        moveTo(cx + u * 0.08f, top + u * 0.3f); lineTo(cx + u * 0.17f, top + u * 0.46f); lineTo(cx + u * 0.06f, top + u * 0.42f); close()
    }, c.accent)
    drawCircle(Color(0xFF8EC5E8), u * 0.04f, Offset(cx, top + u * 0.17f))
    twinkle(Offset(cx, top + u * 0.29f), u * 0.03f, MoonGold)
    drawOval(MoonGold.copy(alpha = 0.8f), Offset(cx - u * 0.035f, top + u * 0.43f), Size(u * 0.07f, u * 0.1f))
}

private fun DrawScope.dragon(c: Cover, u: Float) {
    crescent(Offset(size.width * 0.28f, size.height * 0.22f), u * 0.09f, MoonGold)
    // Cave mouth with a warm glow, and a sleepy round dragon curled inside.
    hills(Color(0xFF1E3550), 0.58f)
    val cave = Offset(size.width * 0.5f, size.height * 0.86f)
    drawOval(Color(0xFF10223A), Offset(cave.x - u * 0.3f, cave.y - u * 0.26f), Size(u * 0.6f, u * 0.5f))
    drawCircle(MoonGold.copy(alpha = 0.22f), u * 0.2f, Offset(cave.x, cave.y - u * 0.02f))
    drawOval(c.accent, Offset(cave.x - u * 0.17f, cave.y - u * 0.12f), Size(u * 0.34f, u * 0.2f))
    drawCircle(c.accent, u * 0.08f, Offset(cave.x + u * 0.13f, cave.y - u * 0.1f))
    // closed eye and spikes
    drawArc(Color(0xFF1E3550), 20f, 140f, false, Offset(cave.x + u * 0.12f, cave.y - u * 0.13f), Size(u * 0.05f, u * 0.03f), style = Stroke(u * 0.012f))
    for (i in 0..2) drawCircle(Color(0xFF5FB8A4), u * 0.025f, Offset(cave.x - u * 0.08f + i * u * 0.07f, cave.y - u * 0.12f))
    // zzz
    twinkle(Offset(cave.x + u * 0.26f, cave.y - u * 0.3f), u * 0.025f, StarLight)
    twinkle(Offset(cave.x + u * 0.32f, cave.y - u * 0.38f), u * 0.018f, StarLight)
}

private fun DrawScope.lighthouse(c: Cover, u: Float) {
    crescent(Offset(size.width * 0.22f, size.height * 0.18f), u * 0.08f, MoonGold)
    val baseY = size.height * 0.8f
    val cx = size.width * 0.62f
    // beam
    drawPath(Path().apply {
        moveTo(cx, size.height * 0.33f); lineTo(0f, size.height * 0.2f); lineTo(0f, size.height * 0.42f); close()
    }, Brush.horizontalGradient(listOf(Color.Transparent, c.accent.copy(alpha = 0.35f)), endX = cx))
    // cliff
    drawPath(Path().apply {
        moveTo(size.width * 0.35f, size.height); lineTo(size.width * 0.45f, baseY); lineTo(size.width, baseY - u * 0.03f); lineTo(size.width, size.height); close()
    }, Color(0xFF233E57))
    // tower
    drawPath(Path().apply {
        moveTo(cx - u * 0.09f, baseY); lineTo(cx - u * 0.06f, size.height * 0.38f); lineTo(cx + u * 0.06f, size.height * 0.38f); lineTo(cx + u * 0.09f, baseY); close()
    }, Color(0xFFFFF6EA))
    for (k in 0..1) {
        val y = size.height * (0.5f + k * 0.14f)
        drawRect(Color(0xFFF4A9A0), Offset(cx - u * 0.08f, y), Size(u * 0.16f, u * 0.045f))
    }
    drawRect(c.accent, Offset(cx - u * 0.05f, size.height * 0.31f), Size(u * 0.1f, size.height * 0.07f))
    drawCircle(c.accent.copy(alpha = 0.35f), u * 0.09f, Offset(cx, size.height * 0.345f))
    drawPath(Path().apply {
        moveTo(cx - u * 0.07f, size.height * 0.31f); lineTo(cx, size.height * 0.26f); lineTo(cx + u * 0.07f, size.height * 0.31f); close()
    }, Color(0xFF2B3A6E))
    // owl on the rail
    val owl = Offset(cx + u * 0.12f, size.height * 0.42f)
    drawOval(Color(0xFFC9B8E8), Offset(owl.x - u * 0.035f, owl.y - u * 0.05f), Size(u * 0.07f, u * 0.09f))
    drawCircle(Color.White, u * 0.014f, Offset(owl.x - u * 0.014f, owl.y - u * 0.02f))
    drawCircle(Color.White, u * 0.014f, Offset(owl.x + u * 0.014f, owl.y - u * 0.02f))
    // sea
    drawRect(Color(0xFF1A3352), Offset(0f, size.height * 0.86f), Size(size.width * 0.45f, size.height * 0.14f))
    for (i in 0..3) drawArc(Color.White.copy(alpha = 0.25f), 200f, 140f, false,
        Offset(size.width * (0.02f + i * 0.1f), size.height * 0.88f), Size(u * 0.08f, u * 0.04f), style = Stroke(u * 0.01f))
}

private fun DrawScope.blankets(c: Cover, u: Float) {
    crescent(Offset(size.width * 0.25f, size.height * 0.2f), u * 0.08f, MoonGold)
    cloudBand(Color.White.copy(alpha = 0.3f), 0.3f)
    cloudBand(Color.White.copy(alpha = 0.45f), 0.18f)
    // a patchwork quilt floating on the clouds
    val left = size.width * 0.22f
    val top = size.height * 0.38f
    val cell = u * 0.11f
    val colors = listOf(c.accent, Color(0xFF8FD9C8), Color(0xFFC9B8E8), Color(0xFFFFE3A3))
    for (r in 0..2) for (col in 0..4) {
        drawRoundRect(colors[(r + col) % colors.size], Offset(left + col * cell, top + r * cell), Size(cell * 0.94f, cell * 0.94f),
            androidx.compose.ui.geometry.CornerRadius(cell * 0.2f))
    }
    for (i in 0..4) twinkle(Offset(left + i * cell + cell * 0.47f, top + cell * 0.47f), cell * 0.12f, Color.White.copy(alpha = 0.7f))
}

private fun DrawScope.train(c: Cover, u: Float) {
    crescent(Offset(size.width * 0.3f, size.height * 0.22f), u * 0.09f, MoonGold)
    hills(Color(0xFF2A3C70), 0.62f)
    hills(Color(0xFF22325F), 0.74f)
    val railY = size.height * 0.8f
    drawLine(Color(0xFF8D96C9), Offset(0f, railY), Offset(size.width, railY), strokeWidth = u * 0.012f)
    val x0 = size.width * 0.14f
    val w = u * 0.2f
    val h = u * 0.13f
    for (i in 0..2) {
        val x = x0 + i * (w + u * 0.03f)
        val col = if (i == 2) c.accent else Color(0xFFC9B8E8)
        drawRoundRect(col, Offset(x, railY - h - u * 0.04f), Size(w, h), androidx.compose.ui.geometry.CornerRadius(u * 0.03f))
        drawRoundRect(StarLight.copy(alpha = 0.9f), Offset(x + w * 0.2f, railY - h - u * 0.01f), Size(w * 0.6f, h * 0.4f),
            androidx.compose.ui.geometry.CornerRadius(u * 0.02f))
        drawCircle(Color(0xFF1B2350), u * 0.025f, Offset(x + w * 0.25f, railY - u * 0.03f))
        drawCircle(Color(0xFF1B2350), u * 0.025f, Offset(x + w * 0.75f, railY - u * 0.03f))
    }
    // chimney and soft puffs
    val ex = x0 + 2 * (w + u * 0.03f) + w * 0.7f
    drawRect(c.accent, Offset(ex, railY - h - u * 0.1f), Size(u * 0.04f, u * 0.07f))
    drawCircle(Color.White.copy(alpha = 0.5f), u * 0.035f, Offset(ex + u * 0.04f, railY - h - u * 0.15f))
    drawCircle(Color.White.copy(alpha = 0.35f), u * 0.045f, Offset(ex + u * 0.1f, railY - h - u * 0.22f))
}

/** Each sound's orb colour and icon (Sounds tab, Tonight's sounds card). */
fun soundColor(kind: SoundKind): Color = when (kind) {
    SoundKind.WHITE -> Color(0xFFDCD8F0)
    SoundKind.PINK -> Color(0xFFF4B6C8)
    SoundKind.BROWN -> Color(0xFFD2A98A)
    SoundKind.RAIN -> Color(0xFF8EC5E8)
    SoundKind.OCEAN -> Color(0xFF7FB0E0)
    SoundKind.FAN -> Color(0xFFA9D8C8)
    SoundKind.HEARTBEAT -> Color(0xFFF4A9A0)
    SoundKind.MUSIC_BOX -> Color(0xFFFFD58A)
}

fun soundIcon(kind: SoundKind): ImageVector = when (kind) {
    SoundKind.WHITE, SoundKind.PINK, SoundKind.BROWN -> Icons.Filled.GraphicEq
    SoundKind.RAIN -> Icons.Filled.WaterDrop
    SoundKind.OCEAN -> Icons.Filled.Waves
    SoundKind.FAN -> Icons.Filled.Air
    SoundKind.HEARTBEAT -> Icons.Filled.Favorite
    SoundKind.MUSIC_BOX -> Icons.Filled.MusicNote
}

/** Dark ink for icons drawn on a pastel orb. */
val OrbInk = Color(0xFF26294F)
