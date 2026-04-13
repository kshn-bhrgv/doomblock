package com.example.doomblock.ui.component

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doomblock.ui.theme.*
import com.example.doomblock.ui.viewmodel.DailyTotal
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Smooth terrain-wave chart drawn with Catmull-Rom → cubic Bézier interpolation.
 *
 *  • Gradient fill below the curve
 *  • Glowing dot on the peak data-point
 *  • Day-labels along the bottom
 *  • Tap any point → dashed vertical line + value tooltip; tap again to dismiss
 *  • Animated entrance: wave rises from the baseline
 */
@Composable
fun UsageWave(
    data: List<DailyTotal>,
    modifier: Modifier = Modifier,
    waveColor: Color = IndigoPrimary,
    highlightColor: Color = SkyBlue,
    showLabels: Boolean = true
) {
    if (data.isEmpty()) return

    val maxMs = data.maxOf { it.totalMs }.coerceAtLeast(1L)

    val revealAnim = remember { Animatable(0f) }
    LaunchedEffect(data) {
        revealAnim.snapTo(0f)
        revealAnim.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
    }
    val reveal = revealAnim.value

    var selectedIdx by remember(data) { mutableStateOf<Int?>(null) }

    val textMeasurer = rememberTextMeasurer()
    val labelStyle   = TextStyle(color = OnDarkVariant, fontSize = 10.sp)
    val tooltipStyle = TextStyle(color = OnDark, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    val labelHeight  = if (showLabels) 24.dp else 0.dp

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp + labelHeight)
            .pointerInput(data) {
                // Use Initial pass so we see the event before the LazyColumn scroll
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: continue
                        if (!change.pressed) continue        // only care about down
                        val downPos = change.position

                        // Wait for up without significant vertical movement → treat as tap
                        var isStillTap = true
                        var upPos = downPos
                        while (true) {
                            val next = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val nc = next.changes.firstOrNull() ?: break
                            upPos = nc.position
                            if (abs(upPos.y - downPos.y) > 20f) { isStillTap = false }
                            if (!nc.pressed) break
                        }

                        if (isStillTap) {
                            val w   = size.width.toFloat()
                            val n   = data.size
                            val idx = when {
                                n <= 1 -> 0
                                else   -> (upPos.x / (w / (n - 1))).roundToInt().coerceIn(0, n - 1)
                            }
                            selectedIdx = if (selectedIdx == idx) null else idx
                        }
                    }
                }
            }
    ) {
        val w        = size.width
        val chartH   = size.height - labelHeight.toPx()
        val topPad   = chartH * 0.08f
        val usableH  = chartH - topPad
        val baseline = chartH
        val n        = data.size

        fun xOf(i: Int) = if (n == 1) w / 2f else w * i / (n - 1).toFloat()

        // Animated points (wave rises during entrance animation)
        val points = data.mapIndexed { i, d ->
            val frac = (d.totalMs.toFloat() / maxMs) * reveal
            Offset(xOf(i), baseline - frac * usableH)
        }

        // Stable points at full height (used for selection indicator so it doesn't drift)
        val stablePoints = data.mapIndexed { i, d ->
            val frac = d.totalMs.toFloat() / maxMs
            Offset(xOf(i), baseline - frac * usableH)
        }

        // ── Smooth curve (Catmull-Rom → Bézier) ──────────────────────────────
        val curvePath = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                val p0 = if (i > 1) points[i - 2] else points[i - 1]
                val p1 = points[i - 1]
                val p2 = points[i]
                val p3 = if (i < points.size - 1) points[i + 1] else points[i]
                cubicTo(
                    p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                    p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                    p2.x, p2.y
                )
            }
        }

        // ── Gradient fill ─────────────────────────────────────────────────────
        drawPath(
            path  = Path().apply {
                addPath(curvePath)
                lineTo(points.last().x, baseline)
                lineTo(points.first().x, baseline)
                close()
            },
            brush = Brush.verticalGradient(
                0.0f to waveColor.copy(alpha = 0.35f),
                0.6f to waveColor.copy(alpha = 0.10f),
                1.0f to Color.Transparent,
                startY = points.minOf { it.y }, endY = baseline
            )
        )

        // ── Wave stroke ───────────────────────────────────────────────────────
        drawPath(
            path  = curvePath,
            brush = Brush.horizontalGradient(
                listOf(waveColor.copy(alpha = 0.5f), waveColor, highlightColor)
            ),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // ── Peak glow dot ─────────────────────────────────────────────────────
        val peakIdx = data.indices.maxByOrNull { data[it].totalMs } ?: 0
        val peak    = points[peakIdx]
        drawCircle(color = highlightColor.copy(alpha = 0.25f), radius = 14.dp.toPx(), center = peak)
        drawCircle(color = highlightColor.copy(alpha = 0.5f),  radius = 7.dp.toPx(),  center = peak)
        drawCircle(color = highlightColor,                     radius = 4.dp.toPx(),  center = peak)

        // ── Small dots on non-peak data points ────────────────────────────────
        points.forEachIndexed { i, pt ->
            if (i != peakIdx && data[i].totalMs > 0) {
                drawCircle(color = waveColor.copy(alpha = 0.6f), radius = 2.5.dp.toPx(), center = pt)
            }
        }

        // ── Selection indicator ───────────────────────────────────────────────
        selectedIdx?.let { idx ->
            val pt  = stablePoints[idx]
            val day = data[idx]

            // Dashed vertical line from top padding to baseline
            drawLine(
                color       = OnDark.copy(alpha = 0.22f),
                start       = Offset(pt.x, topPad),
                end         = Offset(pt.x, baseline),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect  = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
            )

            // Ring + filled dot at the data point
            drawCircle(color = waveColor.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = pt)
            drawCircle(color = waveColor,                     radius = 5.dp.toPx(),  center = pt)
            drawCircle(color = OnDark,                        radius = 2.dp.toPx(),  center = pt)

            // Tooltip
            val text     = "${day.dayLabel}  ${fmtMs(day.totalMs)}"
            val measured = textMeasurer.measure(text, tooltipStyle)
            val padH     = 10.dp.toPx()
            val padV     = 6.dp.toPx()
            val boxW     = measured.size.width + padH * 2
            val boxH     = measured.size.height + padV * 2
            val boxX     = (pt.x - boxW / 2f).coerceIn(4.dp.toPx(), w - boxW - 4.dp.toPx())
            val boxY     = (pt.y - boxH - 10.dp.toPx()).coerceAtLeast(topPad)

            drawRoundRect(
                color        = NavySurface,
                topLeft      = Offset(boxX, boxY),
                size         = Size(boxW, boxH),
                cornerRadius = CornerRadius(8.dp.toPx())
            )
            drawRoundRect(
                color        = waveColor.copy(alpha = 0.45f),
                topLeft      = Offset(boxX, boxY),
                size         = Size(boxW, boxH),
                cornerRadius = CornerRadius(8.dp.toPx()),
                style        = Stroke(width = 1.dp.toPx())
            )
            drawText(measured, topLeft = Offset(boxX + padH, boxY + padV))
        }

        // ── Day labels ────────────────────────────────────────────────────────
        if (showLabels) {
            val labelY = chartH + 4.dp.toPx()
            val step   = if (n <= 7) 1 else 5
            data.forEachIndexed { i, d ->
                if (d.dayLabel.isNotEmpty() && (i % step == 0 || i == n - 1)) {
                    val result = textMeasurer.measure(d.dayLabel, labelStyle)
                    drawText(result, topLeft = Offset(xOf(i) - result.size.width / 2f, labelY))
                }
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
