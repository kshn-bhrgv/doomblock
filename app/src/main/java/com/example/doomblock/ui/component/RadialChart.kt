package com.example.doomblock.ui.component

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doomblock.ui.theme.*
import com.example.doomblock.ui.viewmodel.DailyTotal
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Radial / sunburst chart — each spoke is one calendar day.
 *
 *  • Spokes radiate from an inner ring outward; length ∝ usage.
 *  • Today's spoke is highlighted in [highlightColor].
 *  • Tap any spoke → it highlights white and the center label shows that day's value.
 *  • Tap the same spoke again to dismiss.
 *  • Animated entrance: all spokes grow outward simultaneously.
 */
@Composable
fun RadialChart(
    data: List<DailyTotal>,
    centerLabel: String,
    centerSub: String = "",
    modifier: Modifier = Modifier,
    size: Dp = 230.dp,
    barColor: Color = IndigoPrimary,
    highlightColor: Color = SkyBlue,
    todayIndex: Int = data.lastIndex
) {
    if (data.isEmpty()) return

    val maxMs = data.maxOf { it.totalMs }.coerceAtLeast(1L)
    var selectedIdx by remember(data) { mutableStateOf<Int?>(null) }

    val revealAnim = remember { Animatable(0f) }
    LaunchedEffect(data) {
        revealAnim.snapTo(0f)
        revealAnim.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val reveal = revealAnim.value

    // Center label switches to the tapped spoke's info
    val displayLabel = selectedIdx?.let { fmtMs(data[it].totalMs) } ?: centerLabel
    val displaySub   = selectedIdx?.let { data[it].dayLabel } ?: centerSub

    val n          = data.size
    val angleStep  = 360f / n
    val startAngle = -90f          // 12 o'clock

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(data) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val change = event.changes.firstOrNull() ?: continue
                            if (!change.pressed) continue
                            val downPos = change.position

                            var isStillTap = true
                            var upPos = downPos
                            while (true) {
                                val next = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val nc = next.changes.firstOrNull() ?: break
                                upPos = nc.position
                                if (abs(upPos.y - downPos.y) > 20f) isStillTap = false
                                if (!nc.pressed) break
                            }

                            if (isStillTap) {
                                val w  = this.size.width.toFloat()
                                val h  = this.size.height.toFloat()
                                val cx = w / 2f
                                val cy = h / 2f
                                val outerR = minOf(w, h) / 2f * 0.92f
                                val innerR = outerR * 0.38f
                                val dx = upPos.x - cx
                                val dy = upPos.y - cy
                                val distance = sqrt(dx * dx + dy * dy)

                                if (distance < innerR * 0.75f) {
                                    selectedIdx = null
                                } else {
                                    val angleDeg  = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                    val normalised = ((angleDeg - startAngle + 360f) % 360f)
                                    val idx = ((normalised / angleStep).roundToInt() % n).coerceIn(0, n - 1)
                                    selectedIdx = if (selectedIdx == idx) null else idx
                                }
                            }
                        }
                    }
                }
        ) {
            val cx      = this.size.width / 2f
            val cy      = this.size.height / 2f
            val outerR  = this.size.minDimension / 2f * 0.92f
            val innerR  = outerR * 0.38f
            val maxBarR = outerR - innerR
            val barWidth = (2 * Math.PI * innerR / n * 0.55f).toFloat().coerceIn(2f, 10f)

            // Inner ring
            drawCircle(
                color  = barColor.copy(alpha = 0.06f),
                radius = innerR,
                center = Offset(cx, cy),
                style  = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
            )
            // Outer ghost ring
            drawCircle(
                color  = barColor.copy(alpha = 0.04f),
                radius = outerR,
                center = Offset(cx, cy),
                style  = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
            )

            // ── Spokes ───────────────────────────────────────────────────────
            data.forEachIndexed { i, day ->
                val angleDeg = startAngle + i * angleStep
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val cosA     = cos(angleRad).toFloat()
                val sinA     = sin(angleRad).toFloat()

                val frac   = (day.totalMs.toFloat() / maxMs) * reveal
                val barLen = innerR + maxBarR * frac.coerceIn(0f, 1f)

                val sx = cx + innerR * cosA
                val sy = cy + innerR * sinA
                val ex = cx + barLen * cosA
                val ey = cy + barLen * sinA

                val isToday    = i == todayIndex
                val isPeak     = day.totalMs == maxMs && day.totalMs > 0
                val isSelected = i == selectedIdx

                val spokeColor = when {
                    isSelected -> OnDark
                    isToday    -> highlightColor
                    isPeak     -> AmberWarning
                    else       -> barColor
                }

                // Glow bloom (drawn first, underneath)
                if ((isToday || isPeak || isSelected) && frac > 0.01f) {
                    drawLine(
                        color       = spokeColor.copy(alpha = if (isSelected) 0.35f else 0.25f),
                        start       = Offset(sx, sy),
                        end         = Offset(ex, ey),
                        strokeWidth = barWidth * (if (isSelected) 4f else 2.5f),
                        cap         = StrokeCap.Round
                    )
                }

                // Main spoke
                if (frac > 0.01f) {
                    drawLine(
                        brush       = Brush.linearGradient(
                            colors = listOf(spokeColor.copy(alpha = 0.5f), spokeColor),
                            start  = Offset(sx, sy),
                            end    = Offset(ex, ey)
                        ),
                        start       = Offset(sx, sy),
                        end         = Offset(ex, ey),
                        strokeWidth = barWidth * (if (isSelected) 1.6f else 1f),
                        cap         = StrokeCap.Round
                    )
                } else {
                    // Tiny dot for zero-usage days
                    drawLine(
                        color       = barColor.copy(alpha = if (isSelected) 0.3f else 0.12f),
                        start       = Offset(sx, sy),
                        end         = Offset(cx + (innerR + 3f) * cosA, cy + (innerR + 3f) * sinA),
                        strokeWidth = barWidth * 0.6f,
                        cap         = StrokeCap.Round
                    )
                }

                // Tip dot for today or selected
                if ((isToday || isSelected) && frac > 0.01f) {
                    drawCircle(
                        color  = spokeColor,
                        radius = barWidth * 1.1f,
                        center = Offset(ex, ey)
                    )
                }
            }
        }

        // ── Center label (updates on spoke selection) ─────────────────────────
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text       = displayLabel,
                fontSize   = (size.value * 0.11f).sp,
                fontWeight = FontWeight.Bold,
                color      = OnDark
            )
            if (displaySub.isNotEmpty()) {
                Text(
                    text     = displaySub,
                    fontSize = (size.value * 0.055f).sp,
                    color    = if (selectedIdx != null) IndigoLight else OnDarkVariant
                )
            }
        }
    }
}

private fun fmtMs(ms: Long): String {
    val h = ms / 3_600_000L
    val m = (ms % 3_600_000L) / 60_000L
    return when {
        h > 0L -> "${h}h ${m}m"
        m > 0L -> "${m}m"
        else   -> "${ms / 1000}s"
    }
}
