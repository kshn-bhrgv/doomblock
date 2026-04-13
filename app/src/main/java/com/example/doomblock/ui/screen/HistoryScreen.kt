package com.example.doomblock.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doomblock.data.db.entity.InstallHistoryEntity
import com.example.doomblock.ui.theme.*
import com.example.doomblock.ui.viewmodel.AppUsageViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(viewModel: AppUsageViewModel) {
    val history    by viewModel.instagramHistory.collectAsState()
    val dailyUsage by viewModel.dailyUsage.collectAsState()

    val instagramToday = dailyUsage
        .firstOrNull { it.packageName.contains("instagram", ignoreCase = true) }
        ?.totalMs ?: 0L

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBlack),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(NavyDeep, SpaceBlack)))
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Column {
                    Text("Tracking", style = MaterialTheme.typography.labelLarge, color = OnDarkVariant)
                    Text(
                        "Instagram History",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = OnDark
                    )
                }
            }
        }

        // Stats strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HistStatCard(
                    label = "Installs",
                    value = "${history.count { it.eventType == "INSTALL" }}",
                    color = EmeraldGreen,
                    modifier = Modifier.weight(1f)
                )
                HistStatCard(
                    label = "Uninstalls",
                    value = "${history.count { it.eventType == "UNINSTALL" }}",
                    color = CoralRed,
                    modifier = Modifier.weight(1f)
                )
                HistStatCard(
                    label = "Today",
                    value = formatDuration(instagramToday),
                    color = AmberWarning,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (history.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp, start = 24.dp, end = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📋", fontSize = 40.sp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "No install/uninstall events recorded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnDarkVariant
                        )
                        Text(
                            "Events are captured when Instagram is installed or removed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnDarkVariant
                        )
                    }
                }
            }
        } else {
            item {
                Text(
                    "Event log",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = OnDark,
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp)
                )
            }

            items(history) { event ->
                HistoryEventRow(event)
            }
        }
    }
}

@Composable
private fun HistStatCard(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier  = modifier,
        colors    = CardDefaults.cardColors(containerColor = NavySurface),
        shape     = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = OnDarkVariant)
        }
    }
}

@Composable
private fun HistoryEventRow(event: InstallHistoryEntity) {
    val isInstall  = event.eventType == "INSTALL"
    val accentColor = if (isInstall) EmeraldGreen else CoralRed
    val icon       = if (isInstall) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp
    val label      = if (isInstall) "Installed" else "Uninstalled"
    val fmt        = SimpleDateFormat("MMM d, yyyy  HH:mm", Locale.getDefault())

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(NavySurface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Timeline dot with icon
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text       = label,
                style      = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color      = accentColor
            )
            Text(
                text  = fmt.format(Date(event.timestampMs)),
                style = MaterialTheme.typography.bodySmall,
                color = OnDarkVariant
            )
        }
    }
}
