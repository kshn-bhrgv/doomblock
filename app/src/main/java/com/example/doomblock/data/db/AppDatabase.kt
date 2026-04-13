package com.example.doomblock.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.doomblock.data.db.dao.AppDirectoryDao
import com.example.doomblock.data.db.dao.AppGoalDao
import com.example.doomblock.data.db.dao.InstallHistoryDao
import com.example.doomblock.data.db.dao.UsageLogDao
import com.example.doomblock.data.db.entity.AppDirectoryEntity
import com.example.doomblock.data.db.entity.AppGoalEntity
import com.example.doomblock.data.db.entity.InstallHistoryEntity
import com.example.doomblock.data.db.entity.UsageLogEntity

@Database(
    entities = [
        AppDirectoryEntity::class,
        UsageLogEntity::class,
        InstallHistoryEntity::class,
        AppGoalEntity::class,
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun appDirectoryDao(): AppDirectoryDao
    abstract fun usageLogDao(): UsageLogDao
    abstract fun installHistoryDao(): InstallHistoryDao
    abstract fun appGoalDao(): AppGoalDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `app_goals` " +
                    "(`packageName` TEXT NOT NULL, `goalMs` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`packageName`))"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "doomblock.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
