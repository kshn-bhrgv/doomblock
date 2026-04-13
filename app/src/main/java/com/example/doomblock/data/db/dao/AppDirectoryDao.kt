package com.example.doomblock.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.doomblock.data.db.entity.AppDirectoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDirectoryDao {

    /** Insert or update a record. Used during bootstrap and on PACKAGE_ADDED. */
    @Upsert
    suspend fun upsert(entity: AppDirectoryEntity)

    /** Insert or update multiple records. Used during the one-time bootstrap scan. */
    @Upsert
    suspend fun upsertAll(entities: List<AppDirectoryEntity>)

    /** All known apps (installed and ghost), ordered by name. */
    @Query("SELECT * FROM app_directory ORDER BY appName ASC")
    fun getAll(): Flow<List<AppDirectoryEntity>>

    /** Synchronous version for use inside background coroutines (Dispatchers.IO). */
    @Query("SELECT * FROM app_directory ORDER BY appName ASC")
    fun getAllSync(): List<AppDirectoryEntity>

    /** Look up a single app by package name. Returns null if never seen before. */
    @Query("SELECT * FROM app_directory WHERE packageName = :pkg LIMIT 1")
    suspend fun getByPackage(pkg: String): AppDirectoryEntity?

    /** Mark an app as uninstalled without removing the row. */
    @Query("UPDATE app_directory SET isCurrentlyInstalled = 0 WHERE packageName = :pkg")
    suspend fun markUninstalled(pkg: String)
}
