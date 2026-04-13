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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doomblock.ui.theme.*

/** One ring = one app. */
data class RingData(
    val label: String,
    val fraction: Float,   // 0 .. 1  (usage / maxUsage)
    val color: Color
)

/** Palette assigned to top-N apps (Instagram always gets CoralRed). */
val RING_PALETTE = listOf(
    IndigoPrimary,          // #1
    SkyBlue,                // #2
    EmeraldGreen,           // #3
    AmberWarning,           // #4
    Color(0xFFFF6B9D),      // #5  rose-pink
)

/**
 * Concentric activity rings — each ring represents one app's relative usage.
 * The outermost ring = top app (always 100 %). Inner rings are proportional.
 * Each ring has a glow bloom drawn underneath for a neon look.
 *
 * Center shows [centerLabel] in large bold text.
 */
@Composable
fun ActivityRings(
    rings: List<RingData>,
    centerLabel: String,
    centerSub: String = "",
    size: Dp = 210.dp,
    modifier: Modifier = Modifier
) {
    // Animate each ring with stagger
    val animatedFractions = rings.mapIndexed { i, ring ->
        val anim = remember { Animatable(0f) }
        LaunchedEffect(ring) {
            kotlinx.coroutines.delay(i * 80L)
            anim.animateTo(
                ring.fraction.coerceIn(0f, 1f),
                animationSpec = tween(900, easing = FastOutSlowInEasing)
            )
        }
        anim
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val ringCount   = rings.size.coerceAtMost(5)
            val maxSweep    = 270f
            val ringWidth   = size.toPx() * 0.055f          // ~12 dp feel
            val glowExtra   = ringWidth * 0.8f
            val gapBetween  = ringWidth * 1.65f              // ring center-to-center distance

            // Track color (very faint)
            val trackAlpha = 0.08f

            for (i in 0 until ringCount) {
                val frac    = animatedFractions.getOrNull(i)?.value ?: 0f
                val color   = rings[i].color
                val inset   = ringWidth / 2f + i * gapBetween + glowExtra
                val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
                val topLeft = Offset(inset, inset)

                // ── Track arc ────────────────────────────────────
                drawArc(
                    color      = color.copy(alpha = trackAlpha),
                    startAngle = 135f,
                    sweepAngle = maxSweep,
                    useCenter  = false,
                    topLeft    = topLeft,
                    size       = arcSize,
                    style      = Stroke(width = ringWidth, cap = StrokeCap.Round)
                )

                if (frac > 0f) {
                    // ── Glow bloom ───────────────────────────────
                    drawArc(
                        color      = color.copy(alpha = 0.18f),
                        startAngle = 135f,
                        sweepAngle = maxSweep * frac,
                        useCenter  = false,
                        topLeft    = topLeft,
                        size       = arcSize,
                        style      = Stroke(width = ringWidth + glowExtra, cap = StrokeCap.Round)
                    )

                    // ── Main arc ─────────────────────────────────
                    drawArc(
                        color      = color,
                        startAngle = 135f,
                        sweepAngle = maxSweep * frac,
                        useCenter  = false,
                        topLeft    = topLeft,
                        size       = arcSize,
                        style      = Stroke(width = ringWidth, cap = StrokeCap.Round)
                    )
                }
            }
        }

        // ── Center label ─────────────────────────────────────────
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text       = centerLabel,
                fontSize   = (size.value * 0.16f).sp,
                fontWeight = FontWeight.Bold,
                color      = OnDark
            )
            if (centerSub.isNotEmpty()) {
                Text(
                    text     = centerSub,
                    fontSize = (size.value * 0.065f).sp,
                    color    = OnDarkVariant
                )
            }
        }
    }
}
