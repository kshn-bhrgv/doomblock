package com.example.doomblock.data.db.entity

import androidx.room.Entity

/**
 * Stores cumulative foreground usage time per app per calendar day.
 * The composite primary key (packageName + dateEpochDay) means one row
 * per app per day; the service upserts into it as usage accumulates.
 */
@Entity(
    tableName = "usage_log",
    primaryKeys = ["packageName", "dateEpochDay"]
)
data class UsageLogEntity(
    val packageName: String,
    val dateEpochDay: Long,   // java.time.LocalDate.toEpochDay()
    val totalMs: Long         // cumulative foreground ms for this day
)
