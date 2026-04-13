package com.example.doomblock.ui.viewmodel

import android.app.AppOpsManager
import android.app.Application
import android.app.usage.UsageEvents
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.doomblock.data.db.AppDatabase
import com.example.doomblock.service.WindowTrackerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ── Public data models ────────────────────────────────────────────────────────

data class AppUsageItem(
    val packageName: String,
    val appName: String,
    val totalMs: Long,
    val isInstalled: Boolean
)

/** One point in any time-series chart. epochMs is used for peak-day labelling. */
data class DailyTotal(
    val dayLabel: String,
    val totalMs: Long,
    val epochMs: Long = 0L
)

/** One hour bucket for the daily hourly chart (hour = 0..23). */
data class HourlyTotal(
    val hour: Int,
    val totalMs: Long
)

/** Per-app aggregate for a multi-day period (weekly or monthly). */
data class AppPeriodUsage(
    val packageName: String,
    val appName: String,
    val totalMs: Long,
    val avgPerDayMs: Long,
    val peakDayLabel: String,
    val peakDayMs: Long,
    val isInstalled: Boolean
)

/** All stats needed to render the App Detail screen (initial load, today). */
data class AppDetailStats(
    val packageName: String,
    val appName: String,
    val isInstalled: Boolean,
    // These are kept for the initial load; per-tab navigated data lives in separate StateFlows
    val todayMs: Long,
    val weeklyTotal: Long,
    val weeklyAvgPerDay: Long,
    val weeklyPeakLabel: String,
    val weeklyPeakMs: Long,
    val weeklyHistory: List<DailyTotal>,
    val monthlyTotal: Long,
    val monthlyAvgPerDay: Long,
    val monthlyPeakLabel: String,
    val monthlyPeakMs: Long,
    val monthlyWeekBars: List<DailyTotal>,
    val monthlyDailyHistory: List<DailyTotal> = emptyList()
)

/** Navigable per-day data for the App Detail "Daily" tab. */
data class AppDayView(
    val dayLabel: String,           // "Today", "Yesterday", "Mon, Apr 12"
    val usageMs: Long,
    val hourlyData: List<HourlyTotal>
)

/** Navigable period data for App Detail weekly / monthly tabs. */
data class AppPeriodView(
    val periodLabel: String,        // "Apr 7 – Apr 13" | "April 2026"
    val history: List<DailyTotal>,  // chart data
    val total: Long,
    val avgPerDay: Long,
    val peakLabel: String,
    val peakMs: Long
)

data class PermissionState(
    val hasOverlay: Boolean,
    val hasUsageStats: Boolean,
    val hasAccessibility: Boolean
)

// ── ViewModel ─────────────────────────────────────────────────────────────────

class AppUsageViewModel(app: Application) : AndroidViewModel(app) {

    private val db  = AppDatabase.getInstance(app)
    private val pm  = app.packageManager
    private val usm = app.getSystemService(UsageStatsManager::class.java)

    // ── Stats screen flows ────────────────────────────────────────────────────

    private val _dailyUsage = MutableStateFlow<List<AppUsageItem>>(emptyList())
    val dailyUsage: StateFlow<List<AppUsageItem>> = _dailyUsage

    private val _dailyHourlyTotals = MutableStateFlow<List<HourlyTotal>>(emptyList())
    val dailyHourlyTotals: StateFlow<List<HourlyTotal>> = _dailyHourlyTotals

    private val _weeklyTotals = MutableStateFlow<List<DailyTotal>>(emptyList())
    val weeklyTotals: StateFlow<List<DailyTotal>> = _weeklyTotals

    private val _weeklyAppUsage = MutableStateFlow<List<AppPeriodUsage>>(emptyList())
    val weeklyAppUsage: StateFlow<List<AppPeriodUsage>> = _weeklyAppUsage

    private val _monthlyAppUsage = MutableStateFlow<List<AppPeriodUsage>>(emptyList())
    val monthlyAppUsage: StateFlow<List<AppPeriodUsage>> = _monthlyAppUsage

    private val _monthlyWeekBars = MutableStateFlow<List<DailyTotal>>(emptyList())
    val monthlyWeekBars: StateFlow<List<DailyTotal>> = _monthlyWeekBars

    private val _monthlyDailyTotals = MutableStateFlow<List<DailyTotal>>(emptyList())
    val monthlyDailyTotals: StateFlow<List<DailyTotal>> = _monthlyDailyTotals

    // ── Stats navigation offsets ──────────────────────────────────────────────
    // 0 = current period; positive = further back

    private val _dailyOffset   = MutableStateFlow(0)   // days back
    private val _weeklyOffset  = MutableStateFlow(0)   // calendar-weeks back
    private val _monthlyOffset = MutableStateFlow(0)   // calendar-months back
    val dailyOffset:   StateFlow<Int> = _dailyOffset
    val weeklyOffset:  StateFlow<Int> = _weeklyOffset
    val monthlyOffset: StateFlow<Int> = _monthlyOffset

    // ── App detail flows ──────────────────────────────────────────────────────

    private val _selectedAppDetail = MutableStateFlow<AppDetailStats?>(null)
    val selectedAppDetail: StateFlow<AppDetailStats?> = _selectedAppDetail

    // Per-tab navigable views (independent of each other)
    private val _detailDayView   = MutableStateFlow<AppDayView?>(null)
    private val _detailWeekView  = MutableStateFlow<AppPeriodView?>(null)
    private val _detailMonthView = MutableStateFlow<AppPeriodView?>(null)
    val detailDayView:   StateFlow<AppDayView?>    = _detailDayView
    val detailWeekView:  StateFlow<AppPeriodView?> = _detailWeekView
    val detailMonthView: StateFlow<AppPeriodView?> = _detailMonthView

    // App detail navigation offsets
    private val _detailDayOffset   = MutableStateFlow(0)
    private val _detailWeekOffset  = MutableStateFlow(0)
    private val _detailMonthOffset = MutableStateFlow(0)
    val detailDayOffset:   StateFlow<Int> = _detailDayOffset
    val detailWeekOffset:  StateFlow<Int> = _detailWeekOffset
    val detailMonthOffset: StateFlow<Int> = _detailMonthOffset

    // Package currently shown in App Detail (needed for navigation re-queries)
    @Volatile private var currentDetailPkg: String = ""

    // ── Instagram history ─────────────────────────────────────────────────────
    val instagramHistory = db.installHistoryDao()
        .getForPackage(WindowTrackerService.PKG_INSTAGRAM)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ── Permissions ───────────────────────────────────────────────────────────
    private val _permissions = MutableStateFlow(checkPermissions())
    val permissions: StateFlow<PermissionState> = _permissions

    init { refresh() }

    // ── Primary refresh (calendar-aligned, offset=0) ──────────────────────────

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            val nameCache = db.appDirectoryDao().getAllSync()
                .associate { it.packageName to it.appName }
            val today = LocalDate.now()

            // Reset offsets to "current" period
            _dailyOffset.value   = 0
            _weeklyOffset.value  = 0
            _monthlyOffset.value = 0

            // Daily (today)
            val startOfDay = dayStartMs(today)
            val todayMap   = usm.queryAndAggregateUsageStats(startOfDay, System.currentTimeMillis())
            _dailyUsage.value        = deriveDailyUsage(todayMap, nameCache)
            _dailyHourlyTotals.value = deriveHourlyTotals(today)

            // Calendar week: Mon of current week → today
            val (weekStart, weekEnd) = calendarWeek(weeksBack = 0)
            val weekMaps = buildDailyMapsForRange(weekStart, weekEnd)
            _weeklyTotals.value   = deriveWeeklyTotals(weekMaps, weekEnd)
            _weeklyAppUsage.value = derivePeriodAppUsage(weekMaps, weekMaps.size, nameCache)

            // Calendar month: 1st of current month → today
            val (monthStart, monthEnd) = calendarMonth(monthsBack = 0)
            val monthMaps = buildDailyMapsForRange(monthStart, monthEnd)
            _monthlyAppUsage.value    = derivePeriodAppUsage(monthMaps, monthMaps.size, nameCache)
            _monthlyWeekBars.value    = deriveMonthlyWeekBars(monthMaps)
            _monthlyDailyTotals.value = deriveMonthlyDailyTotals(monthMaps)

            _permissions.value = checkPermissions()
        }
    }

    // ── Stats navigation ──────────────────────────────────────────────────────

    fun navigateDailyBy(delta: Int) {
        val newOffset = (_dailyOffset.value - delta).coerceIn(0, 89)
        if (newOffset == _dailyOffset.value) return
        _dailyOffset.value = newOffset
        viewModelScope.launch(Dispatchers.IO) {
            val nameCache = db.appDirectoryDao().getAllSync().associate { it.packageName to it.appName }
            val targetDay = LocalDate.now().minusDays(newOffset.toLong())
            val startMs   = dayStartMs(targetDay)
            val endMs     = if (newOffset == 0) System.currentTimeMillis() else startMs + 86_400_000L
            val statsMap  = usm.queryAndAggregateUsageStats(startMs, endMs)
            _dailyUsage.value        = deriveDailyUsage(statsMap, nameCache)
            _dailyHourlyTotals.value = deriveHourlyTotals(targetDay)
        }
    }

    fun navigateWeeklyBy(delta: Int) {
        val newOffset = (_weeklyOffset.value - delta).coerceIn(0, 52)
        if (newOffset == _weeklyOffset.value) return
        _weeklyOffset.value = newOffset
        viewModelScope.launch(Dispatchers.IO) {
            val nameCache      = db.appDirectoryDao().getAllSync().associate { it.packageName to it.appName }
            val (wStart, wEnd) = calendarWeek(newOffset)
            val weekMaps       = buildDailyMapsForRange(wStart, wEnd)
            _weeklyTotals.value   = deriveWeeklyTotals(weekMaps, wEnd)
            _weeklyAppUsage.value = derivePeriodAppUsage(weekMaps, weekMaps.size, nameCache)
        }
    }

    fun navigateMonthlyBy(delta: Int) {
        val newOffset = (_monthlyOffset.value - delta).coerceIn(0, 23)
        if (newOffset == _monthlyOffset.value) return
        _monthlyOffset.value = newOffset
        viewModelScope.launch(Dispatchers.IO) {
            val nameCache        = db.appDirectoryDao().getAllSync().associate { it.packageName to it.appName }
            val (mStart, mEnd)   = calendarMonth(newOffset)
            val monthMaps        = buildDailyMapsForRange(mStart, mEnd)
            _monthlyDailyTotals.value = deriveMonthlyDailyTotals(monthMaps)
            _monthlyAppUsage.value    = derivePeriodAppUsage(monthMaps, monthMaps.size, nameCache)
            _monthlyWeekBars.value    = deriveMonthlyWeekBars(monthMaps)
        }
    }

    // ── App detail ────────────────────────────────────────────────────────────

    fun loadAppDetail(packageName: String) {
        currentDetailPkg = packageName
        _selectedAppDetail.value = null
        _detailDayOffset.value   = 0
        _detailWeekOffset.value  = 0
        _detailMonthOffset.value = 0
        _detailDayView.value     = null
        _detailWeekView.value    = null
        _detailMonthView.value   = null
        viewModelScope.launch(Dispatchers.IO) {
            val nameCache = db.appDirectoryDao().getAllSync().associate { it.packageName to it.appName }
            _selectedAppDetail.value = buildAppDetail(packageName, nameCache)
            // Pre-populate all three views at offset=0
            _detailDayView.value   = buildAppDayView(packageName, LocalDate.now(), 0)
            _detailWeekView.value  = buildAppWeekView(packageName, 0)
            _detailMonthView.value = buildAppMonthView(packageName, 0)
        }
    }

    fun clearAppDetail() {
        currentDetailPkg = ""
        _selectedAppDetail.value = null
        _detailDayView.value     = null
        _detailWeekView.value    = null
        _detailMonthView.value   = null
    }

    // ── App detail navigation ─────────────────────────────────────────────────

    fun navigateDetailDayBy(delta: Int) {
        val pkg = currentDetailPkg.ifEmpty { return }
        val newOffset = (_detailDayOffset.value - delta).coerceIn(0, 89)
        if (newOffset == _detailDayOffset.value) return
        _detailDayOffset.value = newOffset
        _detailDayView.value   = null   // show spinner while loading
        viewModelScope.launch(Dispatchers.IO) {
            _detailDayView.value = buildAppDayView(pkg, LocalDate.now().minusDays(newOffset.toLong()), newOffset)
        }
    }

    fun navigateDetailWeekBy(delta: Int) {
        val pkg = currentDetailPkg.ifEmpty { return }
        val newOffset = (_detailWeekOffset.value - delta).coerceIn(0, 52)
        if (newOffset == _detailWeekOffset.value) return
        _detailWeekOffset.value = newOffset
        _detailWeekView.value   = null
        viewModelScope.launch(Dispatchers.IO) {
            _detailWeekView.value = buildAppWeekView(pkg, newOffset)
        }
    }

    fun navigateDetailMonthBy(delta: Int) {
        val pkg = currentDetailPkg.ifEmpty { return }
        val newOffset = (_detailMonthOffset.value - delta).coerceIn(0, 23)
        if (newOffset == _detailMonthOffset.value) return
        _detailMonthOffset.value = newOffset
        _detailMonthView.value   = null
        viewModelScope.launch(Dispatchers.IO) {
            _detailMonthView.value = buildAppMonthView(pkg, newOffset)
        }
    }

    // ── Goal ─────────────────────────────────────────────────────────────────

    fun goalFlow(packageName: String): Flow<Long?> =
        db.appGoalDao().observe(packageName).map { it?.goalMs }

    fun setAppGoal(packageName: String, goalMs: Long?) {
        viewModelScope.launch(Dispatchers.IO) {
            if (goalMs == null || goalMs <= 0L) {
                db.appGoalDao().delete(packageName)
            } else {
                db.appGoalDao().upsert(
                    com.example.doomblock.data.db.entity.AppGoalEntity(packageName, goalMs)
                )
            }
        }
    }

    // ── Permissions ───────────────────────────────────────────────────────────

    fun refreshPermissions() { _permissions.value = checkPermissions() }

    // ── Calendar helpers ──────────────────────────────────────────────────────

    /** Returns (weekStart=Monday, weekEnd) for the given [weeksBack] offset. */
    fun calendarWeek(weeksBack: Int): Pair<LocalDate, LocalDate> {
        val today        = LocalDate.now()
        val daysToMon    = (today.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
        val thisMonday   = today.minusDays(daysToMon.toLong())
        val weekStart    = thisMonday.minusWeeks(weeksBack.toLong())
        val weekEnd      = if (weeksBack == 0) today else weekStart.plusDays(6) // Sunday
        return weekStart to weekEnd
    }

    /** Returns (monthStart=1st, monthEnd) for the given [monthsBack] offset. */
    fun calendarMonth(monthsBack: Int): Pair<LocalDate, LocalDate> {
        val today      = LocalDate.now()
        val target     = today.minusMonths(monthsBack.toLong())
        val monthStart = target.withDayOfMonth(1)
        val monthEnd   = if (monthsBack == 0) today
                         else target.withDayOfMonth(target.lengthOfMonth())
        return monthStart to monthEnd
    }

    // ── Core query helpers ────────────────────────────────────────────────────

    private fun buildDailyMaps(
        today: LocalDate,
        days: Int
    ): List<Pair<LocalDate, Map<String, UsageStats>>> {
        return (days - 1 downTo 0).map { daysBack ->
            val day     = today.minusDays(daysBack.toLong())
            val startMs = dayStartMs(day)
            val endMs   = if (daysBack == 0) System.currentTimeMillis()
                          else startMs + 86_400_000L
            day to usm.queryAndAggregateUsageStats(startMs, endMs)
        }
    }

    /** Build daily maps for an arbitrary [from..to] range (inclusive). */
    private fun buildDailyMapsForRange(
        from: LocalDate,
        to: LocalDate
    ): List<Pair<LocalDate, Map<String, UsageStats>>> {
        val today = LocalDate.now()
        return generateSequence(from) { it.plusDays(1) }
            .takeWhile { !it.isAfter(to) }
            .map { day ->
                val startMs = dayStartMs(day)
                val endMs   = if (day == today) System.currentTimeMillis()
                              else startMs + 86_400_000L
                day to usm.queryAndAggregateUsageStats(startMs, endMs)
            }
            .toList()
    }

    // ── Derivations ───────────────────────────────────────────────────────────

    private fun deriveDailyUsage(
        todayMap: Map<String, UsageStats>,
        nameCache: Map<String, String>
    ): List<AppUsageItem> =
        todayMap.values
            .filter { it.totalTimeInForeground > 0 }
            .map { stat ->
                AppUsageItem(
                    packageName = stat.packageName,
                    appName     = resolveAppName(stat.packageName, nameCache),
                    totalMs     = stat.totalTimeInForeground,
                    isInstalled = isInstalled(stat.packageName)
                )
            }
            .sortedByDescending { it.totalMs }

    /**
     * Builds 24 hourly buckets for [targetDay].
     * If [filterPkg] is non-null, only counts sessions for that specific app.
     */
    private fun deriveHourlyTotals(
        targetDay: LocalDate,
        filterPkg: String? = null
    ): List<HourlyTotal> {
        val today    = LocalDate.now()
        val dayStart = dayStartMs(targetDay)
        val dayEnd   = if (targetDay == today) System.currentTimeMillis()
                       else dayStart + 86_400_000L
        val buckets  = LongArray(24)

        val events = usm.queryEvents(dayStart, dayEnd) ?: return emptyHourlyList()
        val event  = UsageEvents.Event()

        if (filterPkg == null) {
            // All-apps mode: track whichever app is in foreground
            var activePkg  : String? = null
            var activeStart: Long    = 0L
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        if (activePkg == null) { activePkg = event.packageName; activeStart = event.timeStamp }
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED  -> {
                        if (activePkg != null) { distributeToHours(buckets, activeStart, event.timeStamp, dayStart); activePkg = null }
                    }
                }
            }
            if (activePkg != null) distributeToHours(buckets, activeStart, dayEnd, dayStart)
        } else {
            // Per-app mode: only RESUMED/PAUSED events for this package
            var sessionStart: Long? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.packageName != filterPkg) continue
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> { sessionStart = event.timeStamp }
                    UsageEvents.Event.ACTIVITY_PAUSED  -> {
                        sessionStart?.let { distributeToHours(buckets, it, event.timeStamp, dayStart) }
                        sessionStart = null
                    }
                }
            }
            sessionStart?.let { distributeToHours(buckets, it, dayEnd, dayStart) }
        }

        return buckets.mapIndexed { h, ms -> HourlyTotal(h, ms) }
    }

    /** Distributes [fromMs..toMs) across hour buckets. */
    private fun distributeToHours(buckets: LongArray, fromMs: Long, toMs: Long, dayStartMs: Long) {
        if (toMs <= fromMs) return
        var cursor = fromMs.coerceAtLeast(dayStartMs)
        val end    = toMs.coerceAtMost(dayStartMs + 86_400_000L)
        while (cursor < end) {
            val hour      = ((cursor - dayStartMs) / 3_600_000L).toInt().coerceIn(0, 23)
            val hourEndMs = dayStartMs + (hour + 1) * 3_600_000L
            val sliceEnd  = minOf(end, hourEndMs)
            buckets[hour] += sliceEnd - cursor
            cursor         = sliceEnd
        }
    }

    private fun emptyHourlyList(): List<HourlyTotal> = (0 until 24).map { HourlyTotal(it, 0L) }

    private fun deriveWeeklyTotals(
        weekMaps: List<Pair<LocalDate, Map<String, UsageStats>>>,
        weekEnd: LocalDate
    ): List<DailyTotal> =
        weekMaps.map { (day, statsMap) ->
            DailyTotal(
                dayLabel = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                totalMs  = statsMap.values.sumOf { it.totalTimeInForeground },
                epochMs  = dayStartMs(day)
            )
        }

    private fun derivePeriodAppUsage(
        dayMaps: List<Pair<LocalDate, Map<String, UsageStats>>>,
        days: Int,
        nameCache: Map<String, String>
    ): List<AppPeriodUsage> {
        val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        data class DayEntry(val label: String, val usageMs: Long)
        val byPkg = mutableMapOf<String, MutableList<DayEntry>>()

        dayMaps.forEach { (day, statsMap) ->
            val label = dateFmt.format(Date(dayStartMs(day)))
            statsMap.values
                .filter { it.totalTimeInForeground > 0 }
                .forEach { stat ->
                    byPkg.getOrPut(stat.packageName) { mutableListOf() }
                        .add(DayEntry(label, stat.totalTimeInForeground))
                }
        }

        return byPkg.mapNotNull { (pkg, entries) ->
            val total = entries.sumOf { it.usageMs }
            if (total == 0L) return@mapNotNull null
            val peak  = entries.maxByOrNull { it.usageMs }!!
            AppPeriodUsage(
                packageName  = pkg,
                appName      = resolveAppName(pkg, nameCache),
                totalMs      = total,
                avgPerDayMs  = total / days.coerceAtLeast(1),
                peakDayLabel = peak.label,
                peakDayMs    = peak.usageMs,
                isInstalled  = isInstalled(pkg)
            )
        }.sortedByDescending { it.totalMs }
    }

    /** Week bars: split dayMaps into 7-day chunks and label W1, W2, … */
    private fun deriveMonthlyWeekBars(
        dayMaps: List<Pair<LocalDate, Map<String, UsageStats>>>
    ): List<DailyTotal> {
        val result = mutableListOf<DailyTotal>()
        var w = 1
        var i = 0
        while (i < dayMaps.size) {
            val end   = (i + 7).coerceAtMost(dayMaps.size)
            val slice = dayMaps.subList(i, end)
            result += DailyTotal(
                dayLabel = "W$w",
                totalMs  = slice.sumOf { (_, m) -> m.values.sumOf { it.totalTimeInForeground } },
                epochMs  = dayStartMs(slice.first().first)
            )
            i += 7; w++
        }
        return result
    }

    private fun deriveMonthlyDailyTotals(
        dayMaps: List<Pair<LocalDate, Map<String, UsageStats>>>
    ): List<DailyTotal> {
        val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        return dayMaps.map { (day, statsMap) ->
            DailyTotal(
                dayLabel = dateFmt.format(Date(dayStartMs(day))),
                totalMs  = statsMap.values.sumOf { it.totalTimeInForeground },
                epochMs  = dayStartMs(day)
            )
        }
    }

    // ── App detail builders ───────────────────────────────────────────────────

    private fun buildAppDetail(packageName: String, nameCache: Map<String, String>): AppDetailStats {
        // Still load a 30-day block for the legacy `selectedAppDetail` fields used in the header
        val today    = LocalDate.now()
        val dateFmt  = SimpleDateFormat("MMM d", Locale.getDefault())
        val startDay = today.minusDays(29)

        val history30: List<DailyTotal> = (0 until 30).map { i ->
            val day        = startDay.plusDays(i.toLong())
            val dayStartMs = dayStartMs(day)
            val dayEndMs   = if (i == 29) System.currentTimeMillis() else dayStartMs + 86_400_000L
            val usageMs    = usm.queryAndAggregateUsageStats(dayStartMs, dayEndMs)[packageName]
                                ?.totalTimeInForeground ?: 0L
            DailyTotal(dayLabel = dateFmt.format(Date(dayStartMs)), totalMs = usageMs, epochMs = dayStartMs)
        }

        val weeklyHistory: List<DailyTotal> = (0 until 7).map { i ->
            val entry = history30[23 + i]
            val day   = today.minusDays((6 - i).toLong())
            DailyTotal(
                dayLabel = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                totalMs  = entry.totalMs,
                epochMs  = entry.epochMs
            )
        }

        val monthlyWeekBars: List<DailyTotal> =
            listOf(0..6, 7..13, 14..20, 21..29).mapIndexed { w, range ->
                DailyTotal("W${w + 1}", history30.slice(range).sumOf { it.totalMs })
            }

        val todayMs      = history30.last().totalMs
        val weeklyTotal  = weeklyHistory.sumOf { it.totalMs }
        val weeklyPeak   = weeklyHistory.maxByOrNull { it.totalMs }
        val monthlyTotal = history30.sumOf { it.totalMs }
        val monthlyPeak  = history30.maxByOrNull { it.totalMs }

        return AppDetailStats(
            packageName         = packageName,
            appName             = resolveAppName(packageName, nameCache),
            isInstalled         = isInstalled(packageName),
            todayMs             = todayMs,
            weeklyTotal         = weeklyTotal,
            weeklyAvgPerDay     = if (weeklyTotal > 0) weeklyTotal / 7 else 0L,
            weeklyPeakLabel     = weeklyPeak?.dayLabel ?: "—",
            weeklyPeakMs        = weeklyPeak?.totalMs ?: 0L,
            weeklyHistory       = weeklyHistory,
            monthlyTotal        = monthlyTotal,
            monthlyAvgPerDay    = if (monthlyTotal > 0) monthlyTotal / 30 else 0L,
            monthlyPeakLabel    = if ((monthlyPeak?.totalMs ?: 0L) > 0L) monthlyPeak!!.dayLabel else "—",
            monthlyPeakMs       = monthlyPeak?.totalMs ?: 0L,
            monthlyWeekBars     = monthlyWeekBars,
            monthlyDailyHistory = history30
        )
    }

    private fun buildAppDayView(pkg: String, targetDay: LocalDate, daysBack: Int): AppDayView {
        val startMs = dayStartMs(targetDay)
        val endMs   = if (daysBack == 0) System.currentTimeMillis() else startMs + 86_400_000L
        val usageMs = usm.queryAndAggregateUsageStats(startMs, endMs)[pkg]?.totalTimeInForeground ?: 0L
        val hourly  = deriveHourlyTotals(targetDay, filterPkg = pkg)

        val dayFmt  = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        val label   = when (daysBack) {
            0    -> "Today"
            1    -> "Yesterday"
            else -> dayFmt.format(Date(startMs))
        }
        return AppDayView(label, usageMs, hourly)
    }

    private fun buildAppWeekView(pkg: String, weeksBack: Int): AppPeriodView {
        val (wStart, wEnd) = calendarWeek(weeksBack)
        val weekMaps       = buildDailyMapsForRange(wStart, wEnd)
        val dateFmt        = SimpleDateFormat("MMM d", Locale.getDefault())

        val history = weekMaps.map { (day, statsMap) ->
            DailyTotal(
                dayLabel = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                totalMs  = statsMap[pkg]?.totalTimeInForeground ?: 0L,
                epochMs  = dayStartMs(day)
            )
        }

        val total = history.sumOf { it.totalMs }
        val avg   = if (history.isNotEmpty()) total / history.size else 0L
        val peak  = history.maxByOrNull { it.totalMs }
        val label = "${dateFmt.format(Date(dayStartMs(wStart)))} – ${dateFmt.format(Date(dayStartMs(wEnd)))}"

        return AppPeriodView(label, history, total, avg, peak?.dayLabel ?: "—", peak?.totalMs ?: 0L)
    }

    private fun buildAppMonthView(pkg: String, monthsBack: Int): AppPeriodView {
        val (mStart, mEnd) = calendarMonth(monthsBack)
        val monthMaps      = buildDailyMapsForRange(mStart, mEnd)
        val dateFmt        = SimpleDateFormat("MMM d", Locale.getDefault())
        val monthFmt       = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

        val history = monthMaps.map { (day, statsMap) ->
            DailyTotal(
                dayLabel = dateFmt.format(Date(dayStartMs(day))),
                totalMs  = statsMap[pkg]?.totalTimeInForeground ?: 0L,
                epochMs  = dayStartMs(day)
            )
        }

        val total  = history.sumOf { it.totalMs }
        val avg    = if (history.isNotEmpty()) total / history.size else 0L
        val peak   = history.maxByOrNull { it.totalMs }
        val label  = monthFmt.format(Date(dayStartMs(mStart)))

        return AppPeriodView(label, history, total, avg, peak?.dayLabel ?: "—", peak?.totalMs ?: 0L)
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun resolveAppName(pkg: String, cache: Map<String, String>): String =
        try { pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString() }
        catch (_: PackageManager.NameNotFoundException) { cache[pkg] ?: pkg }

    private fun isInstalled(pkg: String): Boolean =
        try { pm.getApplicationInfo(pkg, 0); true }
        catch (_: PackageManager.NameNotFoundException) { false }

    fun dayStartMs(day: LocalDate): Long =
        Calendar.getInstance().apply {
            set(day.year, day.monthValue - 1, day.dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun checkPermissions(): PermissionState {
        val ctx = getApplication<Application>()
        val aom = ctx.getSystemService(AppOpsManager::class.java)
        val usageOp = aom.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(), ctx.packageName
        )
        val a11yEnabled = Settings.Secure.getString(
            ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )?.contains(ctx.packageName) == true
        return PermissionState(
            hasOverlay       = Settings.canDrawOverlays(ctx),
            hasUsageStats    = usageOp == AppOpsManager.MODE_ALLOWED,
            hasAccessibility = a11yEnabled
        )
    }
}
