package com.example.doomblock.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Append-only log of every install and uninstall event for every app.
 * Primarily used to track the Instagram install/uninstall lifecycle.
 */
@Entity(tableName = "install_history")
data class InstallHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val eventType: String,   // "INSTALL" or "UNINSTALL"
    val timestampMs: Long    // epoch millis when the event was received
)
