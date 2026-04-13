package com.example.doomblock.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores a permanent record of every app ever seen on this device.
 * Records are never deleted — this is the "ghost app" directory that
 * preserves human-readable names even after an app is uninstalled.
 */
@Entity(tableName = "app_directory")
data class AppDirectoryEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val firstSeenAt: Long,           // epoch millis of first install
    val lastInstalledAt: Long,       // epoch millis of most recent install
    val isCurrentlyInstalled: Boolean
)
