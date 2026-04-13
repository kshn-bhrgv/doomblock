package com.example.doomblock.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.doomblock.data.db.entity.UsageLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UsageLogDao {

    /** Insert or update usage for a given app+day combination. */
    @Upsert
    suspend fun upsert(entity: UsageLogEntity)

    /** All usage rows for a specific calendar day (epoch day). */
    @Query("SELECT * FROM usage_log WHERE dateEpochDay = :dateEpochDay ORDER BY totalMs DESC")
    fun getForDate(dateEpochDay: Long): Flow<List<UsageLogEntity>>

    /** All usage rows within an inclusive date range (for weekly views). */
    @Query(
        """SELECT * FROM usage_log
           WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
           ORDER BY dateEpochDay ASC, totalMs DESC"""
    )
    fun getForRange(startEpochDay: Long, endEpochDay: Long): Flow<List<UsageLogEntity>>

    /**
     * Daily usage joined with app_directory so every row carries the
     * human-readable app name — works even for uninstalled "ghost" apps.
     */
    @Query(
        """SELECT u.packageName, d.appName, u.totalMs, d.isCurrentlyInstalled
           FROM usage_log u
           INNER JOIN app_directory d ON u.packageName = d.packageName
           WHERE u.dateEpochDay = :dateEpochDay
           ORDER BY u.totalMs DESC"""
    )
    fun getWithAppNames(dateEpochDay: Long): Flow<List<AppUsageWithName>>

    /**
     * Weekly aggregated usage per app joined with app_directory.
     * Returns the sum of usage across all days in the range.
     */
    @Query(
        """SELECT u.packageName, d.appName, SUM(u.totalMs) AS totalMs, d.isCurrentlyInstalled
           FROM usage_log u
           INNER JOIN app_directory d ON u.packageName = d.packageName
           WHERE u.dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
           GROUP BY u.packageName
           ORDER BY totalMs DESC"""
    )
    fun getWeeklyWithAppNames(startEpochDay: Long, endEpochDay: Long): Flow<List<AppUsageWithName>>
}
