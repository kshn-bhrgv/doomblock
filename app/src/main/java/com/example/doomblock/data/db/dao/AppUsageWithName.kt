package com.example.doomblock.data.db.dao

/**
 * Query result model for JOIN between usage_log and app_directory.
 * Always shows the human-readable app name, even for uninstalled apps.
 */
data class AppUsageWithName(
    val packageName: String,
    val appName: String,
    val totalMs: Long,
    val isCurrentlyInstalled: Boolean
)
