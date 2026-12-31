package com.kreativekoala.lullabyhaven.ui.night

import androidx.compose.ui.res.stringResource
import com.kreativekoala.lullabyhaven.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Formats a countdown as H:MM:SS or M:SS. */
fun formatCountdown(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/** A moon-ring dial: the moon-gold (night) or lavender (day) arc shrinks as the sleep timer runs down. */
@Composable
fun TimerDial(active: Boolean, fraction: Float, remainingMs: Long, modifier: Modifier = Modifier) {
    val cozy = com.kreativekoala.lullabyhaven.ui.theme.LocalCozyColors.current
    val track = cozy.onSky.copy(alpha = 0.12f)
    val glow = MaterialTheme.colorScheme.primary
    val halo = cozy.onSky.copy(alpha = 0.06f)
    val label = if (active) {
        stringResource(R.string.timer_dial_cd_active, formatCountdown(remainingMs))
    } else {
        stringResource(R.string.timer_dial_cd_off)
    }
    Box(
        modifier = modifier
            .size(220.dp)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(220.dp)) {
            val stroke = 12.dp.toPx()
            val inset = stroke / 2
            val sz = Size(size.width - stroke, size.height - stroke)
            drawCircle(halo, radius = size.minDimension / 2 - stroke * 1.6f)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), sz, style = Stroke(stroke))
            if (active) {
                drawArc(glow, -90f, 360f * fraction.coerceIn(0f, 1f), false, Offset(inset, inset), sz,
                    style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (active) formatCountdown(remainingMs) else stringResource(R.string.timer_dial_title),
                style = if (active) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium,
                color = cozy.onSky
            )
            Text(
                stringResource(if (active) R.string.timer_dial_fades else R.string.timer_dial_choose),
                style = MaterialTheme.typography.bodyMedium,
                color = cozy.onSkySoft
            )
        }
    }
}
