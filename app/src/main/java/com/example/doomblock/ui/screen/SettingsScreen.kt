package com.example.doomblock.ui.screen

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.doomblock.ui.theme.*
import com.example.doomblock.ui.viewmodel.AppUsageViewModel
import com.example.doomblock.ui.viewmodel.PermissionState

@Composable
fun SettingsScreen(viewModel: AppUsageViewModel) {
    val permissions by viewModel.permissions.collectAsState()
    val context     = LocalContext.current

    val allGranted = permissions.hasUsageStats
            && permissions.hasOverlay
            && permissions.hasAccessibility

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
                    Text("Configuration", style = MaterialTheme.typography.labelLarge, color = OnDarkVariant)
                    Text(
                        "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = OnDark
                    )
                }
            }
        }

        // Overall status banner
        item {
            val bannerColor = if (allGranted) EmeraldGreen else AmberWarning
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bannerColor.copy(alpha = 0.12f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (allGranted) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = bannerColor,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (allGranted)
                        "All permissions granted — DoomBlock is active."
                    else
                        "Some permissions are missing. Tap Fix to grant them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = bannerColor,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Permission cards
        item { Spacer(Modifier.height(8.dp)) }

        item {
            PermissionCard(
                title       = "Usage Access",
                description = "Tracks how long each app is used each day.",
                granted     = permissions.hasUsageStats,
                icon        = Icons.Filled.CheckCircle,
                onFix = {
                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                }
            )
        }

        item {
            PermissionCard(
                title       = "Display Over Other Apps",
                description = "Shows the 10-minute interrupt overlay and Play Store warning.",
                granted     = permissions.hasOverlay,
                icon        = Icons.Filled.CheckCircle,
                onFix = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }
            )
        }

        item {
            PermissionCard(
                title       = "Accessibility Service",
                description = "Detects Instagram & Play Store in the foreground.",
                granted     = permissions.hasAccessibility,
                icon        = Icons.Filled.CheckCircle,
                onFix = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            )
        }

        // Re-check button
        item {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick  = { viewModel.refresh() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                border   = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = Brush.horizontalGradient(listOf(IndigoPrimary, SkyBlue))
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    "Re-check permissions",
                    color = IndigoPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Divider
        item {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                color    = MaterialTheme.colorScheme.surfaceVariant
            )
        }

        // About section
        item {
            Text(
                "About",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = OnDark,
                modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(NavySurface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoRow(label = "Package",             value = context.packageName)
                InfoRow(label = "Interrupt interval",  value = "10 minutes")
                InfoRow(label = "Tracked app",         value = "com.instagram.android")
                InfoRow(label = "Intercept target",    value = "Play Store install page")
                InfoRow(label = "Min SDK",             value = "31 (Android 12)")
            }
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    granted: Boolean,
    icon: ImageVector,
    onFix: () -> Unit
) {
    val accentColor = if (granted) EmeraldGreen else CoralRed

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(NavySurface)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text       = title,
                style      = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color      = OnDark
            )
            Text(
                text  = description,
                style = MaterialTheme.typography.bodySmall,
                color = OnDarkVariant
            )
        }

        if (!granted) {
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onFix,
                colors  = ButtonDefaults.filledTonalButtonColors(
                    containerColor = CoralRed.copy(alpha = 0.15f),
                    contentColor   = CoralRed
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Fix", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = OnDarkVariant)
        Text(value, style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium, color = OnDark)
    }
}
