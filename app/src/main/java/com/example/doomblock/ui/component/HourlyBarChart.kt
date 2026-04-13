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
import com.example.doomblock.ui.viewmodel.HourlyTotal
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 24-bar chart showing today's screen time broken down by hour.
 *
 *  • Each bar = one hour (0 = midnight … 23 = 11 pm)
 *  • Current hour highlighted in [highlightColor]
 *  • Past hours filled, future hours shown as faint ghost bars
 *  • Animated entrance: bars grow upward
 *  • Tap a bar → tooltip with hour label + duration; tap again to dismiss
 */
@Composable
fun HourlyBarChart(
    data: List<HourlyTotal>,                // must be exactly 24 items
    modifier: Modifier = Modifier,
    barColor: Color = IndigoPrimary,
    highlightColor: Color = SkyBlue,
    currentHour: Int = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
) {
    if (data.size != 24) return

    val maxMs = data.maxOf { it.totalMs }.coerceAtLeast(1L)
    var selectedHour by remember(data) { mutableStateOf<Int?>(null) }

    val revealAnim = remember { Animatable(0f) }
    LaunchedEffect(data) {
        revealAnim.snapTo(0f)
        revealAnim.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
    }
    val reveal = revealAnim.value

    val textMeasurer  = rememberTextMeasurer()
    val labelStyle    = TextStyle(color = OnDarkVariant, fontSize = 9.sp)
    val tooltipStyle  = TextStyle(color = OnDark, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    val labelHeight   = 18.dp

    // Hour axis labels shown at 0, 6, 12, 18, 23
    val axisLabels = mapOf(0 to "12am", 6 to "6am", 12 to "12pm", 18 to "6pm", 23 to "11pm")

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp + labelHeight)
            .pointerInput(data) {
                awaitPointerEventScope {
                    while (true) {
                        val event  = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: continue
                        if (!change.pressed) continue
                        val downPos = change.position

                        var isStillTap = true
                        var upPos = downPos
                        while (true) {
                            val next = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val nc   = next.changes.firstOrNull() ?: break
                            upPos = nc.position
                            if (abs(upPos.y - downPos.y) > 20f) isStillTap = false
                            if (!nc.pressed) break
                        }

                        if (isStillTap) {
                            val barSlot = (upPos.x / (size.width / 24f)).toInt().coerceIn(0, 23)
                            selectedHour = if (selectedHour == barSlot) null else barSlot
                        }
                    }
                }
            }
    ) {
        val w       = size.width
        val chartH  = size.height - labelHeight.toPx()
        val topPad  = chartH * 0.06f
        val usableH = chartH - topPad
        val barSlotW = w / 24f
        val barW     = (barSlotW * 0.6f).coerceIn(3f, 14f)
        val gap      = barSlotW - barW

        // ── Bars ──────────────────────────────────────────────────────────────
        data.forEachIndexed { hour, bucket ->
            val isCurrent  = hour == currentHour
            val isFuture   = hour > currentHour
            val isSelected = hour == selectedHour

            val barX = hour * barSlotW + gap / 2f

            // Ghost bar (full height, very faint) — shows the potential scale
            drawRoundRect(
                color        = barColor.copy(alpha = if (isFuture) 0.07f else 0.04f),
                topLeft      = Offset(barX, topPad),
                size         = Size(barW, usableH),
                cornerRadius = CornerRadius(barW / 2f)
            )

            val frac   = (bucket.totalMs.toFloat() / maxMs) * reveal
            val barH   = usableH * frac.coerceIn(0f, 1f)
            val barTop = topPad + usableH - barH

            if (barH > 1f) {
                val color = when {
                    isSelected -> OnDark
                    isCurrent  -> highlightColor
                    else       -> barColor
                }

                // Glow under selected/current
                if (isSelected || isCurrent) {
                    drawRoundRect(
                        color        = color.copy(alpha = 0.22f),
                        topLeft      = Offset(barX - barW * 0.5f, barTop),
                        size         = Size(barW * 2f, barH),
                        cornerRadius = CornerRadius(barW)
                    )
                }

                drawRoundRect(
                    brush        = Brush.verticalGradient(
                        colors = listOf(color.copy(alpha = if (isSelected) 1f else 0.7f), color),
                        startY = barTop,
                        endY   = barTop + barH
                    ),
                    topLeft      = Offset(barX, barTop),
                    size         = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f)
                )
            }
        }

        // ── Selection: dashed line + tooltip ─────────────────────────────────
        selectedHour?.let { hour ->
            val bucket = data[hour]
            val barX   = hour * barSlotW + gap / 2f + barW / 2f   // center of bar

            drawLine(
                color       = OnDark.copy(alpha = 0.18f),
                start       = Offset(barX, topPad),
                end         = Offset(barX, chartH),
                strokeWidth = 1.dp.toPx(),
                pathEffect  = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
            )

            val label    = "${fmtHour(hour)}  ${fmtMs(bucket.totalMs)}"
            val measured = textMeasurer.measure(label, tooltipStyle)
            val padH     = 10.dp.toPx()
            val padV     = 6.dp.toPx()
            val boxW     = measured.size.width + padH * 2
            val boxH     = measured.size.height + padV * 2
            val boxX     = (barX - boxW / 2f).coerceIn(4.dp.toPx(), w - boxW - 4.dp.toPx())
            val frac     = (bucket.totalMs.toFloat() / maxMs)
            val barH     = usableH * frac.coerceIn(0f, 1f)
            val barTop   = topPad + usableH - barH
            val boxY     = (barTop - boxH - 8.dp.toPx()).coerceAtLeast(topPad)

            drawRoundRect(
                color        = NavySurface,
                topLeft      = Offset(boxX, boxY),
                size         = Size(boxW, boxH),
                cornerRadius = CornerRadius(8.dp.toPx())
            )
            drawRoundRect(
                color        = IndigoPrimary.copy(alpha = 0.4f),
                topLeft      = Offset(boxX, boxY),
                size         = Size(boxW, boxH),
                cornerRadius = CornerRadius(8.dp.toPx()),
                style        = Stroke(width = 1.dp.toPx())
            )
            drawText(measured, topLeft = Offset(boxX + padH, boxY + padV))
        }

        // ── Axis labels ───────────────────────────────────────────────────────
        val labelY = chartH + 3.dp.toPx()
        axisLabels.forEach { (hour, text) ->
            val measured = textMeasurer.measure(text, labelStyle)
            val barX     = hour * barSlotW + barSlotW / 2f
            drawText(measured, topLeft = Offset(
                (barX - measured.size.width / 2f).coerceIn(0f, w - measured.size.width.toFloat()),
                labelY
            ))
        }
    }
}

private fun fmtHour(hour: Int): String {
    return when {
        hour == 0  -> "12 am"
        hour < 12  -> "$hour am"
        hour == 12 -> "12 pm"
        else       -> "${hour - 12} pm"
    }
}

private fun fmtMs(ms: Long): String {
    val h = ms / 3_600_000L
    val m = (ms % 3_600_000L) / 60_000L
    return when {
        ms == 0L   -> "—"
        h > 0L     -> "${h}h ${m}m"
        m > 0L     -> "${m}m"
        else       -> "${ms / 1000}s"
    }
}
