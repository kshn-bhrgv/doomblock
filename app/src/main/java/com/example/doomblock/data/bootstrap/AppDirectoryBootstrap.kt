package com.example.doomblock.data.bootstrap

import android.content.Context
import android.content.pm.PackageManager
import com.example.doomblock.data.db.AppDatabase
import com.example.doomblock.data.db.entity.AppDirectoryEntity

/**
 * One-time population of the AppDirectory table.
 *
 * On first launch, scans all currently installed apps via PackageManager and
 * bulk-inserts them into the Room database so the UI always has human-readable
 * names, even for apps that are later uninstalled ("ghost app" retention).
 *
 * A SharedPreferences flag prevents this from re-running on every launch.
 * Intended to be called from MainActivity on a background dispatcher.
 */
object AppDirectoryBootstrap {

    private const val PREFS_NAME = "doomblock_prefs"
    private const val KEY_BOOTSTRAPPED = "app_directory_bootstrapped"

    /**
     * Runs the scan only if it has never been done before.
     * Safe to call on a background coroutine (Dispatchers.IO).
     */
    suspend fun runIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_BOOTSTRAPPED, false)) return

        val pm = context.packageManager
        val nowMs = System.currentTimeMillis()

        val entities = pm.getInstalledApplications(0)
            .map { appInfo ->
                AppDirectoryEntity(
                    packageName = appInfo.packageName,
                    appName = appInfo.loadLabel(pm).toString(),
                    firstSeenAt = nowMs,
                    lastInstalledAt = nowMs,
                    isCurrentlyInstalled = true
                )
            }

        AppDatabase.getInstance(context).appDirectoryDao().upsertAll(entities)

        prefs.edit().putBoolean(KEY_BOOTSTRAPPED, true).apply()
    }
}
