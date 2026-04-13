package com.example.doomblock.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.doomblock.ui.component.AppIcon
import com.example.doomblock.ui.component.CircularUsageGauge
import com.example.doomblock.ui.component.HourlyBarChart
import com.example.doomblock.ui.component.RadialChart
import com.example.doomblock.ui.component.UsageWave
import com.example.doomblock.ui.theme.*
import com.example.doomblock.ui.viewmodel.AppDayView
import com.example.doomblock.ui.viewmodel.AppDetailStats
import com.example.doomblock.ui.viewmodel.AppPeriodView
import com.example.doomblock.ui.viewmodel.AppUsageViewModel
import com.example.doomblock.ui.viewmodel.DailyTotal
import java.time.LocalDate
import java.util.Calendar

private val DETAIL_PERIOD_LABELS = listOf("Daily", "Weekly", "Monthly")

@Composable
fun AppDetailScreen(
    vm: AppUsageViewModel,
    packageName: String,
    onBack: () -> Unit
) {
    val detail         by vm.selectedAppDetail.collectAsState()
    val goalMs         by vm.goalFlow(packageName).collectAsState(initial = null)
    val detailDayView  by vm.detailDayView.collectAsState()
    val detailWeekView by vm.detailWeekView.collectAsState()
    val detailMonthView by vm.detailMonthView.collectAsState()
    val detailDayOffset   by vm.detailDayOffset.collectAsState()
    val detailWeekOffset  by vm.detailWeekOffset.collectAsState()
    val detailMonthOffset by vm.detailMonthOffset.collectAsState()

    var selectedPeriod by remember { mutableIntStateOf(0) }
    var showGoalDialog by remember { mutableStateOf(false) }

    LaunchedEffect(packageName) { vm.loadAppDetail(packageName) }
    DisposableEffect(packageName) { onDispose { vm.clearAppDetail() } }

    if (showGoalDialog) {
        GoalPickerDialog(
            current   = goalMs,
            onSave    = { vm.setAppGoal(packageName, it); showGoalDialog = false },
            onDismiss = { showGoalDialog = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(SpaceBlack),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // ── Header ───────────────────────────────────────────────────────────
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(NavyDeep, SpaceBlack)))
                    .padding(start = 8.dp, end = 24.dp, top = 16.dp, bottom = 20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = OnDark)
                    }
                    Spacer(Modifier.width(4.dp))
                    AppIcon(packageName = packageName, appName = detail?.appName ?: "", size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text       = detail?.appName ?: packageName,
                            style      = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color      = OnDark
                        )
                        if (detail != null && !detail!!.isInstalled)
                            Text("👻 Not installed", style = MaterialTheme.typography.bodySmall, color = OnDarkVariant)
                        else
                            Text(packageName, style = MaterialTheme.typography.bodySmall, color = OnDarkVariant, maxLines = 1)
                    }
                }
            }
        }

        // ── Period selector ──────────────────────────────────────────────────
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavySurface)
                    .padding(4.dp)
            ) {
                DETAIL_PERIOD_LABELS.forEachIndexed { i, label ->
                    val isSelected = i == selectedPeriod
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (isSelected) IndigoPrimary else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { selectedPeriod = i }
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

        // ── Content ──────────────────────────────────────────────────────────
        when (selectedPeriod) {
            0 -> item {
                DailyPanel(
                    view         = detailDayView,
                    offset       = detailDayOffset,
                    goalMs       = goalMs,
                    onBack       = { vm.navigateDetailDayBy(-1) },
                    onForward    = { vm.navigateDetailDayBy(+1) },
                    onEditGoal   = { showGoalDialog = true }
                )
            }
            1 -> item {
                WeeklyPanel(
                    view      = detailWeekView,
                    offset    = detailWeekOffset,
                    onBack    = { vm.navigateDetailWeekBy(-1) },
                    onForward = { vm.navigateDetailWeekBy(+1) }
                )
            }
            2 -> item {
                MonthlyPanel(
                    view      = detailMonthView,
                    offset    = detailMonthOffset,
                    onBack    = { vm.navigateDetailMonthBy(-1) },
                    onForward = { vm.navigateDetailMonthBy(+1) }
                )
            }
        }
    }
}

// ── Shared navigation row ─────────────────────────────────────────────────────

@Composable
private fun PeriodNavRow(
    label: String,
    subLabel: String = "",
    offset: Int,
    maxOffset: Int,
    onBack: () -> Unit,
    onForward: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onBack, enabled = offset < maxOffset, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous",
                tint     = if (offset < maxOffset) OnDark else OnDarkVariant.copy(alpha = 0.3f),
                modifier = Modifier.size(22.dp)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = OnDark)
            if (subLabel.isNotEmpty())
                Text(subLabel, style = MaterialTheme.typography.labelSmall, color = OnDarkVariant)
        }
        IconButton(onClick = onForward, enabled = offset > 0, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next",
                tint     = if (offset > 0) OnDark else OnDarkVariant.copy(alpha = 0.3f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

// ── Daily panel ───────────────────────────────────────────────────────────────

@Composable
private fun DailyPanel(
    view: AppDayView?,
    offset: Int,
    goalMs: Long?,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onEditGoal: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Navigation row
        Card(
            modifier  = Modifier.fillMaxWidth(),
            colors    = CardDefaults.cardColors(containerColor = NavySurface),
            shape     = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                PeriodNavRow(
                    label     = view?.dayLabel ?: "…",
                    subLabel  = "Screen time · hourly",
                    offset    = offset,
                    maxOffset = 89,
                    onBack    = onBack,
                    onForward = onForward
                )
                Spacer(Modifier.height(14.dp))

                if (view == null) {
                    Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = IndigoPrimary, modifier = Modifier.size(28.dp))
                    }
                } else if (view.hourlyData.all { it.totalMs == 0L }) {
                    Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                        Text("No usage data", color = OnDarkVariant)
                    }
                } else {
                    val currentHour = if (offset == 0)
                        Calendar.getInstance().get(Calendar.HOUR_OF_DAY) else 23
                    HourlyBarChart(data = view.hourlyData, currentHour = currentHour)
                }

                if (view != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text  = formatDuration(view.usageMs),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = IndigoPrimary,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Text(
                        "total",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnDarkVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        // Goal section (only meaningful for "Today" / offset=0)
        if (offset == 0) {
            Spacer(Modifier.height(12.dp))
            if (goalMs != null && goalMs > 0L && view != null) {
                DetailStatCard(
                    items = listOf(
                        Triple("Daily limit",  formatDuration(goalMs),                                           OnDarkVariant),
                        Triple("Remaining",
                            formatDuration((goalMs - view.usageMs).coerceAtLeast(0L)),
                            if (view.usageMs < goalMs) EmeraldGreen else CoralRed)
                    )
                )
                Spacer(Modifier.height(8.dp))
            }
            OutlinedButton(
                onClick  = onEditGoal,
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(12.dp),
                colors   = ButtonDefaults.outlinedButtonColors(contentColor = IndigoPrimary),
                border   = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.5f))
            ) {
                Text(
                    text  = if (goalMs != null && goalMs > 0L) "Edit daily limit" else "Set daily limit",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ── Weekly panel ──────────────────────────────────────────────────────────────

@Composable
private fun WeeklyPanel(
    view: AppPeriodView?,
    offset: Int,
    onBack: () -> Unit,
    onForward: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Card(
            modifier  = Modifier.fillMaxWidth(),
            colors    = CardDefaults.cardColors(containerColor = NavySurface),
            shape     = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                PeriodNavRow(
                    label     = view?.periodLabel ?: "…",
                    subLabel  = "Mon – Sun",
                    offset    = offset,
                    maxOffset = 52,
                    onBack    = onBack,
                    onForward = onForward
                )
                Spacer(Modifier.height(12.dp))
                if (view == null) {
                    Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = IndigoPrimary, modifier = Modifier.size(28.dp))
                    }
                } else if (view.history.all { it.totalMs == 0L }) {
                    Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                        Text("No usage data", color = OnDarkVariant, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    UsageWave(data = view.history)
                }
            }
        }

        if (view != null) {
            Spacer(Modifier.height(12.dp))
            DetailStatCard(
                items = listOf(
                    Triple("Weekly total",  formatDuration(view.total),      IndigoPrimary),
                    Triple("Daily average", formatDuration(view.avgPerDay),  SkyBlue),
                    Triple("Peak day",      view.peakLabel,                  AmberWarning),
                    Triple("Peak usage",    formatDuration(view.peakMs),     CoralRed)
                )
            )
            Spacer(Modifier.height(12.dp))
            DayBreakdownList(data = view.history)
        }
    }
}

// ── Monthly panel ─────────────────────────────────────────────────────────────

@Composable
private fun MonthlyPanel(
    view: AppPeriodView?,
    offset: Int,
    onBack: () -> Unit,
    onForward: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier  = Modifier.fillMaxWidth(),
            colors    = CardDefaults.cardColors(containerColor = NavySurface),
            shape     = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PeriodNavRow(
                    label     = view?.periodLabel ?: "…",
                    subLabel  = "1st – last day",
                    offset    = offset,
                    maxOffset = 23,
                    onBack    = onBack,
                    onForward = onForward
                )
                Spacer(Modifier.height(12.dp))
                if (view == null) {
                    Box(Modifier.fillMaxWidth().height(230.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = IndigoPrimary, modifier = Modifier.size(28.dp))
                    }
                } else if (view.history.all { it.totalMs == 0L }) {
                    Box(Modifier.fillMaxWidth().height(230.dp), contentAlignment = Alignment.Center) {
                        Text("No usage data", color = OnDarkVariant, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    val todayIdx = if (offset == 0) LocalDate.now().dayOfMonth - 1 else -1
                    RadialChart(
                        data        = view.history,
                        centerLabel = formatDuration(view.total),
                        centerSub   = view.periodLabel,
                        size        = 230.dp,
                        todayIndex  = todayIdx
                    )
                }
            }
        }

        if (view != null) {
            Spacer(Modifier.height(12.dp))
            DetailStatCard(
                items = listOf(
                    Triple("Monthly total",  formatDuration(view.total),      IndigoPrimary),
                    Triple("Daily average",  formatDuration(view.avgPerDay),  SkyBlue),
                    Triple("Peak day",       view.peakLabel,                  AmberWarning),
                    Triple("Peak usage",     formatDuration(view.peakMs),     CoralRed)
                )
            )
        }
    }
}

// ── Shared sub-composables ────────────────────────────────────────────────────

@Composable
private fun DetailStatCard(items: List<Triple<String, String, androidx.compose.ui.graphics.Color>>) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        colors    = CardDefaults.cardColors(containerColor = NavySurface),
        shape     = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            items.forEachIndexed { i, (label, value, color) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = OnDarkVariant)
                    Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = color)
                }
                if (i < items.lastIndex)
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 0.5.dp)
            }
        }
    }
}

@Composable
private fun DayBreakdownList(data: List<DailyTotal>) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        colors    = CardDefaults.cardColors(containerColor = NavySurface),
        shape     = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                "Day by day",
                style    = MaterialTheme.typography.labelLarge,
                color    = OnDarkVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            val maxMs = data.maxOfOrNull { it.totalMs }?.coerceAtLeast(1L) ?: 1L
            data.forEach { day ->
                val progress = day.totalMs.toFloat() / maxMs
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        day.dayLabel,
                        style    = MaterialTheme.typography.bodySmall,
                        color    = OnDarkVariant,
                        modifier = Modifier.width(40.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    LinearProgressIndicator(
                        progress   = { progress },
                        modifier   = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color      = if (progress > 0.8f) CoralRed else IndigoPrimary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        formatDuration(day.totalMs),
                        style    = MaterialTheme.typography.labelSmall,
                        color    = OnDark,
                        modifier = Modifier.width(60.dp)
                    )
                }
            }
        }
    }
}

// ── Goal picker dialog ────────────────────────────────────────────────────────

@Composable
private fun GoalPickerDialog(
    current: Long?,
    onSave: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val initHours   = if (current != null && current > 0L) (current / 3_600_000L).toInt() else 0
    val initMinutes = if (current != null && current > 0L) ((current % 3_600_000L) / 60_000L).toInt() else 30

    var hours   by remember { mutableIntStateOf(initHours) }
    var minutes by remember { mutableIntStateOf(initMinutes) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape     = RoundedCornerShape(20.dp),
            colors    = CardDefaults.cardColors(containerColor = NavySurface),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Daily limit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = OnDark)
                Spacer(Modifier.height(4.dp))
                Text("App will show a warning when you reach this limit.", style = MaterialTheme.typography.bodySmall, color = OnDarkVariant)
                Spacer(Modifier.height(24.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    TimeSpinner(value = hours,   range = 0..23, label = "h", onInc = { hours   = (hours   + 1).coerceAtMost(23) }, onDec = { hours   = (hours   - 1).coerceAtLeast(0) })
                    Text("  :  ", style = MaterialTheme.typography.headlineSmall, color = OnDarkVariant, fontWeight = FontWeight.Light)
                    TimeSpinner(value = minutes, range = 0..59, label = "m", onInc = { minutes = (minutes + 5).coerceAtMost(55) }, onDec = { minutes = (minutes - 5).coerceAtLeast(0) })
                }

                Spacer(Modifier.height(8.dp))
                val totalMs = hours * 3_600_000L + minutes * 60_000L
                Text(
                    text  = if (totalMs > 0L) formatDuration(totalMs) + " / day" else "No limit",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (totalMs > 0L) IndigoPrimary else OnDarkVariant
                )

                Spacer(Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (current != null && current > 0L) {
                        OutlinedButton(
                            onClick  = { onSave(null) },
                            modifier = Modifier.weight(1f),
                            shape    = RoundedCornerShape(12.dp),
                            colors   = ButtonDefaults.outlinedButtonColors(contentColor = CoralRed),
                            border   = BorderStroke(1.dp, CoralRed.copy(alpha = 0.5f))
                        ) { Text("Remove") }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    Button(
                        onClick  = { onSave(if (totalMs > 0L) totalMs else null) },
                        modifier = Modifier.weight(1f),
                        shape    = RoundedCornerShape(12.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                    ) { Text("Save", color = OnPrimary) }
                }
            }
        }
    }
}

@Composable
private fun TimeSpinner(value: Int, range: IntRange, label: String, onInc: () -> Unit, onDec: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onInc, enabled = value < range.last) {
            Text("▲", color = if (value < range.last) IndigoPrimary else OnDarkVariant, fontSize = 18.sp)
        }
        Text("%02d".format(value), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = OnDark)
        Text(label, style = MaterialTheme.typography.labelSmall, color = OnDarkVariant)
        IconButton(onClick = onDec, enabled = value > range.first) {
            Text("▼", color = if (value > range.first) IndigoPrimary else OnDarkVariant, fontSize = 18.sp)
        }
    }
}
