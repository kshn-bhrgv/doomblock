package com.example.doomblock.ui.component

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doomblock.ui.theme.AmberWarning
import com.example.doomblock.ui.theme.CoralRed
import com.example.doomblock.ui.theme.EmeraldGreen
import com.example.doomblock.ui.theme.IndigoPrimary

/**
 * Animated circular arc gauge showing screen time vs a daily goal.
 * Arc colour transitions: green → amber → coral as usage rises.
 */
@Composable
fun CircularUsageGauge(
    usedMs: Long,
    goalMs: Long = 3 * 60 * 60_000L,   // default goal: 3 hours
    size: Dp = 180.dp,
    strokeWidth: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val fraction = (usedMs.toFloat() / goalMs).coerceIn(0f, 1f)

    // Animate the sweep angle on first composition and whenever data changes
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "gauge"
    )

    val arcColor = when {
        fraction < 0.5f -> lerp(EmeraldGreen, AmberWarning, fraction * 2f)
        else            -> lerp(AmberWarning, CoralRed,     (fraction - 0.5f) * 2f)
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val centerLabel = formatGaugeDuration(usedMs)
    val subLabel    = if (fraction >= 1f) "Goal reached!" else "${(fraction * 100).toInt()}% of goal"

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sw    = strokeWidth.toPx()
            val inset = sw / 2f
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            val topLeft = Offset(inset, inset)

            // Track (background arc)
            drawArc(
                color     = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter  = false,
                topLeft    = topLeft,
                size       = arcSize,
                style      = Stroke(width = sw, cap = StrokeCap.Round)
            )

            // Filled arc — gradient from arcColor lighter to arcColor
            if (animatedFraction > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0f   to arcColor.copy(alpha = 0.6f),
                        0.8f to arcColor,
                        1f   to arcColor,
                        center = Offset(this.size.width / 2f, this.size.height / 2f)
                    ),
                    startAngle = 135f,
                    sweepAngle = 270f * animatedFraction,
                    useCenter  = false,
                    topLeft    = topLeft,
                    size       = arcSize,
                    style      = Stroke(width = sw, cap = StrokeCap.Round)
                )
            }
        }

        // Centre text
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text       = centerLabel,
                fontSize   = (size.value * 0.18f).sp,
                fontWeight = FontWeight.Bold,
                color      = arcColor
            )
            Text(
                text     = subLabel,
                fontSize = (size.value * 0.08f).sp,
                color    = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun lerp(a: Color, b: Color, t: Float): Color {
    val t1 = t.coerceIn(0f, 1f)
    return Color(
        red   = a.red   + (b.red   - a.red)   * t1,
        green = a.green + (b.green - a.green) * t1,
        blue  = a.blue  + (b.blue  - a.blue)  * t1,
        alpha = 1f
    )
}

private fun formatGaugeDuration(ms: Long): String {
    val totalMin = ms / 60_000
    val h = totalMin / 60
    val m = totalMin % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}
