package com.example.doomblock.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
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
import com.example.doomblock.ui.component.ActivityRings
import com.example.doomblock.ui.component.AppIcon
import com.example.doomblock.ui.component.RING_PALETTE
import com.example.doomblock.ui.component.RingData
import com.example.doomblock.ui.theme.CoralRed
import com.example.doomblock.ui.theme.IndigoPrimary
import com.example.doomblock.ui.theme.NavyDeep
import com.example.doomblock.ui.theme.NavySurface
import com.example.doomblock.ui.theme.OnDark
import com.example.doomblock.ui.theme.OnDarkVariant
import com.example.doomblock.ui.theme.SpaceBlack
import com.example.doomblock.ui.viewmodel.AppUsageItem
import com.example.doomblock.ui.viewmodel.AppUsageViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DashboardScreen(viewModel: AppUsageViewModel, onAppClick: (String) -> Unit = {}) {
    val usageList by viewModel.dailyUsage.collectAsState()
    val totalMs   = usageList.sumOf { it.totalMs }

    val dateLabel = remember {
        LocalDate.now().format(
            DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBlack),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // ── Header gradient strip ──────────────────────────────────────────────
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(NavyDeep, SpaceBlack)
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Column {
                    Text(
                        text  = dateLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = OnDarkVariant
                    )
                    Text(
                        text       = "Screen Time",
                        style      = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color      = OnDark
                    )
                }
            }
        }

        // ── Activity Rings (top 5 apps) ──────────────────────────────────────
        item {
            val top5 = usageList.take(5)
            val maxMs = top5.firstOrNull()?.totalMs?.coerceAtLeast(1L) ?: 1L
            val rings = top5.mapIndexed { i, app ->
                RingData(
                    label    = app.appName,
                    fraction = app.totalMs.toFloat() / maxMs,
                    color    = if (app.packageName.contains("instagram", ignoreCase = true))
                                   CoralRed else RING_PALETTE[i % RING_PALETTE.size]
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                ActivityRings(
                    rings       = rings,
                    centerLabel = formatDuration(totalMs),
                    centerSub   = "total today",
                    size        = 210.dp
                )
            }
        }

        if (usageList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp, start = 24.dp, end = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No usage data yet.\nGrant Usage Access in Settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnDarkVariant
                    )
                }
            }
            return@LazyColumn
        }

        // ── Quick-stat chips ───────────────────────────────────────────────────
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatChipCard(
                    label = "Total",
                    value = formatDuration(totalMs),
                    modifier = Modifier.weight(1f)
                )
                StatChipCard(
                    label = "Apps used",
                    value = "${usageList.size}",
                    modifier = Modifier.weight(1f)
                )
                val instaMs = usageList
                    .firstOrNull { it.packageName.contains("instagram", ignoreCase = true) }
                    ?.totalMs ?: 0L
                StatChipCard(
                    label = "Instagram",
                    value = formatDuration(instaMs),
                    valueColor = if (instaMs > 0L) CoralRed else IndigoPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ── Section header ─────────────────────────────────────────────────────
        item {
            Text(
                text       = "Top Apps",
                style      = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color      = OnDark,
                modifier   = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 4.dp)
            )
        }

        // ── App rows ───────────────────────────────────────────────────────────
        items(usageList.take(20)) { item ->
            AppUsageRow(item = item, maxMs = usageList.first().totalMs, onClick = { onAppClick(item.packageName) })
        }
    }
}

@Composable
private fun StatChipCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = IndigoPrimary
) {
    Card(
        modifier = modifier,
        colors   = CardDefaults.cardColors(containerColor = NavySurface),
        shape    = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text       = value,
                fontSize   = 18.sp,
                fontWeight = FontWeight.Bold,
                color      = valueColor
            )
            Text(
                text  = label,
                style = MaterialTheme.typography.labelSmall,
                color = OnDarkVariant
            )
        }
    }
}

@Composable
private fun AppUsageRow(item: AppUsageItem, maxMs: Long, onClick: () -> Unit = {}) {
    val progress  = if (maxMs > 0) item.totalMs.toFloat() / maxMs else 0f
    val isInsta   = item.packageName.contains("instagram", ignoreCase = true)
    val barColor  = if (isInsta) CoralRed else IndigoPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(NavySurface)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App icon
        AppIcon(
            packageName = item.packageName,
            appName     = item.appName,
            size        = 38.dp
        )

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text       = if (!item.isInstalled) "👻 ${item.appName}" else item.appName,
                    style      = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color      = OnDark,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis,
                    modifier   = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text  = formatDuration(item.totalMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = barColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(5.dp))
            LinearProgressIndicator(
                progress     = { progress },
                modifier     = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color        = barColor,
                trackColor   = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = OnDarkVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

internal fun formatDuration(ms: Long): String {
    val totalSec = ms / 1000
    val hours    = totalSec / 3600
    val minutes  = (totalSec % 3600) / 60
    val seconds  = totalSec % 60
    return when {
        hours > 0   -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else        -> "${seconds}s"
    }
}
