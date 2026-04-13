package com.example.doomblock.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.doomblock.data.db.entity.AppGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppGoalDao {

    @Upsert
    suspend fun upsert(entity: AppGoalEntity)

    @Query("DELETE FROM app_goals WHERE packageName = :pkg")
    suspend fun delete(pkg: String)

    @Query("SELECT * FROM app_goals WHERE packageName = :pkg")
    fun observe(pkg: String): Flow<AppGoalEntity?>

    @Query("SELECT * FROM app_goals")
    fun observeAll(): Flow<List<AppGoalEntity>>
}
