package com.example.doomblock.ui.screen

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.doomblock.ui.theme.*
import com.example.doomblock.ui.viewmodel.AppUsageViewModel
import com.example.doomblock.ui.viewmodel.PermissionState

@Composable
fun OnboardingScreen(
    vm: AppUsageViewModel,
    onEnterApp: () -> Unit
) {
    val perms by vm.permissions.collectAsState()
    val context = LocalContext.current

    // Re-check permissions whenever the Activity resumes (user returned from system settings)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Launchers for each system settings screen
    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { vm.refreshPermissions() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(56.dp))

        // ── Logo / header ─────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(IndigoContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Lock,
                contentDescription = null,
                tint     = IndigoPrimary,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "DoomBlock",
            fontSize   = 28.sp,
            fontWeight = FontWeight.Bold,
            color      = OnDark
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "A few permissions are needed\nbefore we can protect your focus.",
            fontSize  = 15.sp,
            color     = OnDarkVariant,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(Modifier.height(36.dp))

        // ── Permission cards ──────────────────────────────────────────────────

        PermissionCard(
            icon        = Icons.Filled.Settings,
            iconTint    = SkyBlue,
            title       = "Usage Access",
            description = "Lets DoomBlock read how long you use each app. Without this, no screen-time data is available.",
            isGranted   = perms.hasUsageStats,
            required    = true,
            onGrant     = {
                settingsLauncher.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
        )

        Spacer(Modifier.height(12.dp))

        PermissionCard(
            icon        = Icons.Filled.Warning,
            iconTint    = AmberWarning,
            title       = "Display Over Other Apps",
            description = "Required to show the 10-minute Instagram interrupt and the Play Store warning overlay.",
            isGranted   = perms.hasOverlay,
            required    = false,
            onGrant     = {
                settingsLauncher.launch(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }
        )

        Spacer(Modifier.height(12.dp))

        PermissionCard(
            icon        = Icons.Filled.Lock,
            iconTint    = EmeraldGreen,
            title       = "Accessibility Service",
            description = "Monitors which app is in the foreground so DoomBlock can trigger timers and intercept the Play Store.",
            isGranted   = perms.hasAccessibility,
            required    = false,
            onGrant     = {
                settingsLauncher.launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        )

        Spacer(Modifier.height(32.dp))

        // ── Status summary ────────────────────────────────────────────────────
        val grantedCount = listOf(perms.hasUsageStats, perms.hasOverlay, perms.hasAccessibility).count { it }
        Text(
            text  = "$grantedCount / 3 permissions granted",
            style = MaterialTheme.typography.bodySmall,
            color = if (grantedCount == 3) EmeraldGreen else OnDarkVariant
        )

        Spacer(Modifier.height(16.dp))

        // ── Enter App button ──────────────────────────────────────────────────
        Button(
            onClick  = onEnterApp,
            enabled  = perms.hasUsageStats,       // minimum to be useful
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape  = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor         = IndigoPrimary,
                disabledContainerColor = IndigoPrimary.copy(alpha = 0.35f)
            )
        ) {
            Text(
                text       = if (perms.hasUsageStats) "Enter App" else "Grant Usage Access to continue",
                fontWeight = FontWeight.SemiBold,
                color      = if (perms.hasUsageStats) OnPrimary else OnDarkVariant,
                fontSize   = 15.sp
            )
        }

        if (!perms.hasUsageStats) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Usage Access is required — the app cannot show any screen-time data without it.",
                style     = MaterialTheme.typography.bodySmall,
                color     = CoralRed.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(40.dp))
    }
}

// ── Permission card ───────────────────────────────────────────────────────────

@Composable
private fun PermissionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    isGranted: Boolean,
    required: Boolean,
    onGrant: () -> Unit
) {
    val borderColor = when {
        isGranted -> EmeraldGreen.copy(alpha = 0.5f)
        required  -> CoralRed.copy(alpha = 0.4f)
        else      -> NavyVariant
    }

    Card(
        modifier  = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(16.dp)),
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = NavySurface),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon box
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }

            Spacer(Modifier.width(14.dp))

            // Text content
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text       = title,
                        fontWeight = FontWeight.SemiBold,
                        color      = OnDark,
                        fontSize   = 14.sp
                    )
                    if (required) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CoralRed.copy(alpha = 0.18f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text("Required", fontSize = 9.sp, color = CoralRed, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(description, fontSize = 12.sp, color = OnDarkVariant, lineHeight = 17.sp)
            }
        }

        // Grant / Granted row
        HorizontalDivider(color = NavyVariant, thickness = 0.5.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            if (isGranted) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint     = EmeraldGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Granted", fontSize = 13.sp, color = EmeraldGreen, fontWeight = FontWeight.Medium)
                }
            } else {
                Text(
                    "Not granted",
                    fontSize = 13.sp,
                    color    = if (required) CoralRed else OnDarkVariant
                )
            }

            if (!isGranted) {
                OutlinedButton(
                    onClick = onGrant,
                    shape   = RoundedCornerShape(10.dp),
                    colors  = ButtonDefaults.outlinedButtonColors(contentColor = IndigoPrimary),
                    border  = androidx.compose.foundation.BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("Grant", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
