package com.example.doomblock.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores an optional daily screen-time goal (in ms) per app.
 * Row absence = no limit set for that app.
 */
@Entity(tableName = "app_goals")
data class AppGoalEntity(
    @PrimaryKey val packageName: String,
    val goalMs: Long
)
