package com.example.doomblock.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.doomblock.data.db.entity.InstallHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InstallHistoryDao {

    /** Append a new install or uninstall event. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: InstallHistoryEntity)

    /** Full event history for a specific package, newest first. */
    @Query(
        "SELECT * FROM install_history WHERE packageName = :pkg ORDER BY timestampMs DESC"
    )
    fun getForPackage(pkg: String): Flow<List<InstallHistoryEntity>>

    /** Full event history across all apps, newest first. */
    @Query("SELECT * FROM install_history ORDER BY timestampMs DESC")
    fun getAll(): Flow<List<InstallHistoryEntity>>

    /** Count of install events for a specific package (e.g. Instagram reinstall count). */
    @Query(
        "SELECT COUNT(*) FROM install_history WHERE packageName = :pkg AND eventType = 'INSTALL'"
    )
    suspend fun getInstallCount(pkg: String): Int
}
