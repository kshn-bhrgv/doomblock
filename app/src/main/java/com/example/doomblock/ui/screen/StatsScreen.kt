package com.example.doomblock.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowRight
import java.time.DayOfWeek
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doomblock.ui.component.AppIcon
import com.example.doomblock.ui.component.HourlyBarChart
import com.example.doomblock.ui.component.RadialChart
import com.example.doomblock.ui.component.UsageWave
import com.example.doomblock.ui.theme.*
import com.example.doomblock.ui.viewmodel.AppPeriodUsage
import com.example.doomblock.ui.viewmodel.AppUsageItem
import com.example.doomblock.ui.viewmodel.AppUsageViewModel
import com.example.doomblock.ui.viewmodel.DailyTotal
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val PERIOD_LABELS = listOf("Daily", "Weekly", "Monthly")

@Composable
fun StatsScreen(viewModel: AppUsageViewModel, onAppClick: (String) -> Unit) {
    val weeklyTotals       by viewModel.weeklyTotals.collectAsState()
    val dailyUsage         by viewModel.dailyUsage.collectAsState()
    val dailyHourlyTotals  by viewModel.dailyHourlyTotals.collectAsState()
    val weeklyAppUsage     by viewModel.weeklyAppUsage.collectAsState()
    val monthlyAppUsage    by viewModel.monthlyAppUsage.collectAsState()
    val monthlyDailyTotals by viewModel.monthlyDailyTotals.collectAsState()

    val dailyOffset   by viewModel.dailyOffset.collectAsState()
    val weeklyOffset  by viewModel.weeklyOffset.collectAsState()
    val monthlyOffset by viewModel.monthlyOffset.collectAsState()

    var selectedPeriod by remember { mutableIntStateOf(0) }

    // Compute human-readable labels for each period's current window
    val today        = LocalDate.now()
    val dateFmtShort = SimpleDateFormat("MMM d", Locale.getDefault())
    val monthFmt     = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    // Calendar week: Monday of (current week minus weeklyOffset weeks) → Sun (or today for current)
    val (weekStart, weekEnd) = calendarWeekDates(weeklyOffset)
    // Calendar month: 1st of target month → last day (or today for current month)
    val (monthStart, monthEnd) = calendarMonthDates(monthlyOffset)

    val dailyLabel: String = when (dailyOffset) {
        0    -> "Today"
        1    -> "Yesterday"
        else -> {
            val day = today.minusDays(dailyOffset.toLong())
            "${day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())}, " +
                dateFmtShort.format(Date(dayStartMs(day)))
        }
    }

    val weeklyLabel: String =
        "${dateFmtShort.format(Date(dayStartMs(weekStart)))} – " +
            dateFmtShort.format(Date(dayStartMs(weekEnd)))

    val monthlyLabel: String = monthFmt.format(Date(dayStartMs(monthStart)))

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBlack),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // ── Header ──────────────────────────────────────────────────────────
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(NavyDeep, SpaceBlack)))
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Column {
                    Text("Overview", style = MaterialTheme.typography.labelLarge, color = OnDarkVariant)
                    Text(
                        "Stats",
                        style      = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color      = OnDark
                    )
                }
            }
        }

        // ── Period selector ──────────────────────────────────────────────────
        item {
            PeriodSelector(
                selected = selectedPeriod,
                onSelect = { selectedPeriod = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // ── Chart card ──────────────────────────────────────────────────────
        item {
            Card(
                modifier  = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors    = CardDefaults.cardColors(containerColor = NavySurface),
                shape     = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // ── Navigation row ─────────────────────────────────────
                    val periodLabel = when (selectedPeriod) {
                        0    -> dailyLabel
                        1    -> weeklyLabel
                        else -> monthlyLabel
                    }
                    val currentOffset = when (selectedPeriod) {
                        0    -> dailyOffset
                        1    -> weeklyOffset
                        else -> monthlyOffset
                    }
                    val maxOffset = when (selectedPeriod) { 0 -> 89; 1 -> 11; else -> 5 }
                    val onBack    = when (selectedPeriod) {
                        0    -> { { viewModel.navigateDailyBy(-1) } }
                        1    -> { { viewModel.navigateWeeklyBy(-1) } }
                        else -> { { viewModel.navigateMonthlyBy(-1) } }
                    }
                    val onForward = when (selectedPeriod) {
                        0    -> { { viewModel.navigateDailyBy(+1) } }
                        1    -> { { viewModel.navigateWeeklyBy(+1) } }
                        else -> { { viewModel.navigateMonthlyBy(+1) } }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick  = onBack,
                            enabled  = currentOffset < maxOffset,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous",
                                tint   = if (currentOffset < maxOffset) OnDark else OnDarkVariant.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text  = periodLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = OnDark,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text  = when (selectedPeriod) {
                                    0    -> "Screen time · hourly"
                                    1    -> "Screen time · 7 days"
                                    else -> "Screen time · 30 days"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = OnDarkVariant
                            )
                        }

                        IconButton(
                            onClick  = onForward,
                            enabled  = currentOffset > 0,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next",
                                tint   = if (currentOffset > 0) OnDark else OnDarkVariant.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // ── Chart ──────────────────────────────────────────────
                    when (selectedPeriod) {
                        0 -> {
                            // Daily → hourly bar chart
                            if (dailyHourlyTotals.isEmpty() || dailyHourlyTotals.all { it.totalMs == 0L }) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(140.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text("No usage data", color = OnDarkVariant) }
                            } else {
                                val currentHour = if (dailyOffset == 0)
                                    Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                                else 23   // past day — all hours are "done", none are future
                                HourlyBarChart(
                                    data        = dailyHourlyTotals,
                                    currentHour = currentHour
                                )
                            }
                        }
                        2 -> {
                            // Monthly → radial sunburst
                            if (monthlyDailyTotals.all { it.totalMs == 0L }) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(230.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text("No usage data", color = OnDarkVariant) }
                            } else {
                                val total = monthlyDailyTotals.sumOf { it.totalMs }
                                // todayIndex: for current month = day-of-month minus 1; past months = -1
                                val todayIdx = if (monthlyOffset == 0) today.dayOfMonth - 1 else -1
                                RadialChart(
                                    data        = monthlyDailyTotals,
                                    centerLabel = formatDuration(total),
                                    centerSub   = monthlyLabel,
                                    size        = 230.dp,
                                    todayIndex  = todayIdx
                                )
                            }
                        }
                        else -> {
                            // Weekly → wave
                            if (weeklyTotals.all { it.totalMs == 0L }) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(160.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text("No usage data", color = OnDarkVariant) }
                            } else {
                                UsageWave(data = weeklyTotals)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    val summaryData = when (selectedPeriod) {
                        0    -> dailyHourlyTotals.map { DailyTotal(fmtHour(it.hour), it.totalMs) }
                        2    -> monthlyDailyTotals
                        else -> weeklyTotals
                    }
                    SummaryRow(
                        data       = summaryData,
                        periodDays = when (selectedPeriod) { 0 -> 1; 2 -> 30; else -> 7 }
                    )
                }
            }
        }

        // ── Section header ───────────────────────────────────────────────────
        item {
            Text(
                text = when (selectedPeriod) {
                    0    -> "$dailyLabel — Top Apps"
                    1    -> "$weeklyLabel — Per App"
                    else -> "$monthlyLabel — Per App"
                },
                style      = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color      = OnDark,
                modifier   = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp)
            )
        }

        // ── App list (period-dependent) ──────────────────────────────────────
        when (selectedPeriod) {
            0 -> {
                if (dailyUsage.isEmpty()) {
                    item { EmptyHint("Grant Usage Access to see app breakdown.") }
                } else {
                    val maxMs = dailyUsage.maxOfOrNull { it.totalMs } ?: 1L
                    itemsIndexed(dailyUsage.take(10)) { index, item ->
                        DailyAppRow(
                            index   = index,
                            item    = item,
                            maxMs   = maxMs,
                            onClick = { onAppClick(item.packageName) }
                        )
                    }
                }
            }

            1 -> {
                if (weeklyAppUsage.isEmpty()) {
                    item { EmptyHint("No weekly data available.") }
                } else {
                    itemsIndexed(weeklyAppUsage.take(15)) { index, item ->
                        PeriodAppRow(
                            index       = index,
                            item        = item,
                            periodLabel = "/ week",
                            onClick     = { onAppClick(item.packageName) }
                        )
                    }
                }
            }

            else -> {
                if (monthlyAppUsage.isEmpty()) {
                    item { EmptyHint("No monthly data available.") }
                } else {
                    itemsIndexed(monthlyAppUsage.take(15)) { index, item ->
                        PeriodAppRow(
                            index       = index,
                            item        = item,
                            periodLabel = "/ month",
                            onClick     = { onAppClick(item.packageName) }
                        )
                    }
                }
            }
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private fun dayStartMs(day: LocalDate): Long =
    java.util.Calendar.getInstance().apply {
        set(day.year, day.monthValue - 1, day.dayOfMonth, 0, 0, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis

/** Mon of (current week – weeksBack) → Sun (or today for current week). */
private fun calendarWeekDates(weeksBack: Int): Pair<LocalDate, LocalDate> {
    val today     = LocalDate.now()
    val daysToMon = (today.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val thisMonday = today.minusDays(daysToMon.toLong())
    val weekStart = thisMonday.minusWeeks(weeksBack.toLong())
    val weekEnd   = if (weeksBack == 0) today else weekStart.plusDays(6)
    return weekStart to weekEnd
}

/** 1st of (current month – monthsBack) → last day (or today for current month). */
private fun calendarMonthDates(monthsBack: Int): Pair<LocalDate, LocalDate> {
    val today      = LocalDate.now()
    val target     = today.minusMonths(monthsBack.toLong())
    val monthStart = target.withDayOfMonth(1)
    val monthEnd   = if (monthsBack == 0) today else target.withDayOfMonth(target.lengthOfMonth())
    return monthStart to monthEnd
}

private fun fmtHour(hour: Int): String = when {
    hour == 0  -> "12am"
    hour < 12  -> "${hour}am"
    hour == 12 -> "12pm"
    else       -> "${hour - 12}pm"
}

// ── Sub-composables ───────────────────────────────────────────────────────────

@Composable
private fun PeriodSelector(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(NavySurface)
            .padding(4.dp)
    ) {
        PERIOD_LABELS.forEachIndexed { i, label ->
            val isSelected = i == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isSelected) IndigoPrimary else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text       = label,
                    style      = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color      = if (isSelected) OnPrimary else OnDarkVariant
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(data: List<DailyTotal>, periodDays: Int) {
    val total   = data.sumOf { it.totalMs }
    val average = if (data.isNotEmpty()) total / data.size else 0L
    val peak    = data.maxOfOrNull { it.totalMs } ?: 0L

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        WeekStatItem("Total",     formatDuration(total),   IndigoPrimary)
        WeekStatItem("Avg",       formatDuration(average), SkyBlue)
        WeekStatItem("Peak",      formatDuration(peak),    CoralRed)
    }
}

@Composable
private fun WeekStatItem(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = OnDarkVariant)
    }
}

@Composable
private fun DailyAppRow(
    index: Int,
    item: AppUsageItem,
    maxMs: Long,
    onClick: () -> Unit
) {
    val isInsta  = item.packageName.contains("instagram", ignoreCase = true)
    val barColor = if (isInsta) CoralRed else IndigoPrimary
    val progress = item.totalMs.toFloat() / maxMs.coerceAtLeast(1L)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NavySurface)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text("${index + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OnDarkVariant)
        }
        Spacer(Modifier.width(10.dp))
        AppIcon(packageName = item.packageName, appName = item.appName, size = 34.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text       = if (!item.isInstalled) "👻 ${item.appName}" else item.appName,
                    style      = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color      = OnDark,
                    modifier   = Modifier.weight(1f),
                    maxLines   = 1, overflow = TextOverflow.Ellipsis
                )
                Text(formatDuration(item.totalMs), style = MaterialTheme.typography.bodySmall,
                    color = barColor, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress   = { progress },
                modifier   = Modifier.fillMaxWidth().height(2.dp),
                color      = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        Spacer(Modifier.width(6.dp))
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = OnDarkVariant, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun PeriodAppRow(
    index: Int,
    item: AppPeriodUsage,
    periodLabel: String,
    onClick: () -> Unit
) {
    val isInsta     = item.packageName.contains("instagram", ignoreCase = true)
    val accentColor = if (isInsta) CoralRed else IndigoPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(NavySurface)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text("${index + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OnDarkVariant)
        }
        Spacer(Modifier.width(10.dp))
        AppIcon(packageName = item.packageName, appName = item.appName, size = 36.dp)
        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text       = if (!item.isInstalled) "👻 ${item.appName}" else item.appName,
                style      = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color      = OnDark,
                maxLines   = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatLabel("Total",   formatDuration(item.totalMs) + " $periodLabel")
                StatLabel("Avg/day", formatDuration(item.avgPerDayMs))
                StatLabel("Peak",    "${item.peakDayLabel} · ${formatDuration(item.peakDayMs)}")
            }
        }

        Spacer(Modifier.width(6.dp))
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = OnDarkVariant, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun StatLabel(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = OnDarkVariant, fontSize = 9.sp)
        Text(value, style = MaterialTheme.typography.labelSmall, color = OnDark, fontWeight = FontWeight.Medium, fontSize = 10.sp)
    }
}

@Composable
private fun EmptyHint(text: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = OnDarkVariant, style = MaterialTheme.typography.bodyMedium)
    }
}
