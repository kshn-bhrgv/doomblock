package com.example.doomblock.ui.component

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doomblock.ui.theme.IndigoPrimary
import com.example.doomblock.ui.theme.SkyBlue
import com.example.doomblock.ui.viewmodel.DailyTotal
import kotlinx.coroutines.delay

/**
 * Animated 7-day bar chart with staggered bar entrance and rounded corners.
 * Bars grow from the bottom with a staggered delay per column.
 */
@Composable
fun WeeklyBarChart(
    data: List<DailyTotal>,
    modifier: Modifier = Modifier
) {
    if (data.isEmpty()) return

    val maxMs = data.maxOf { it.totalMs }.coerceAtLeast(1L)

    // One Animatable per bar, start at 0f, animate to target fraction
    val fractions = remember(data) { data.map { Animatable(0f) } }
    val targets   = data.map { it.totalMs.toFloat() / maxMs }

    // Staggered launch
    LaunchedEffect(data) {
        fractions.forEachIndexed { i, anim ->
            delay(i * 60L)
            anim.animateTo(
                targetValue    = targets[i],
                animationSpec  = tween(durationMillis = 600, easing = FastOutSlowInEasing)
            )
        }
    }

    val primaryColor   = IndigoPrimary
    val secondaryColor = SkyBlue
    val trackColor     = MaterialTheme.colorScheme.surfaceVariant
    val labelColor     = MaterialTheme.colorScheme.onSurfaceVariant

    // today index = last item
    val todayIdx = data.lastIndex

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val count    = data.size
            val gap      = size.width * 0.08f / (count + 1)
            val barWidth = (size.width - gap * (count + 1)) / count
            val maxH     = size.height * 0.9f

            data.forEachIndexed { i, _ ->
                val x        = gap + i * (barWidth + gap)
                val fullH    = maxH
                val filledH  = fractions[i].value * maxH
                val yTrack   = size.height - fullH
                val yFilled  = size.height - filledH

                val isToday = i == todayIdx
                val barBrush = if (isToday)
                    Brush.verticalGradient(
                        colors = listOf(secondaryColor, primaryColor),
                        startY = yFilled,
                        endY   = size.height
                    )
                else
                    Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.9f), primaryColor.copy(alpha = 0.5f)),
                        startY = yFilled,
                        endY   = size.height
                    )

                // Track (empty bar)
                drawRoundRect(
                    color       = trackColor,
                    topLeft     = Offset(x, yTrack),
                    size        = Size(barWidth, fullH),
                    cornerRadius = CornerRadius(6f, 6f)
                )

                // Filled portion
                if (filledH > 1f) {
                    drawRoundRect(
                        brush        = barBrush,
                        topLeft      = Offset(x, yFilled),
                        size         = Size(barWidth, filledH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }

        // Day labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            data.forEachIndexed { i, day ->
                val isToday = i == data.lastIndex
                Text(
                    text      = day.dayLabel,
                    fontSize  = 11.sp,
                    textAlign = TextAlign.Center,
                    color     = if (isToday) IndigoPrimary else labelColor,
                    modifier  = Modifier.weight(1f)
                )
            }
        }
    }
}
