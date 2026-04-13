package com.example.doomblock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import com.example.doomblock.data.db.AppDatabase
import com.example.doomblock.data.db.entity.AppDirectoryEntity
import com.example.doomblock.data.db.entity.InstallHistoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Listens for app installs and uninstalls.
 *
 * PACKAGE_ADDED:
 *   1. Resolve the human-readable app name via PackageManager.
 *   2. Upsert an AppDirectoryEntity (preserves firstSeenAt on reinstalls).
 *   3. Append an InstallHistoryEntity("INSTALL").
 *
 * PACKAGE_FULLY_REMOVED:
 *   1. Mark the AppDirectoryEntity as uninstalled (never delete the row).
 *   2. Append an InstallHistoryEntity("UNINSTALL").
 *
 * goAsync() is used so the coroutine can outlive onReceive() without blocking
 * the main thread.
 */
class AppInstallReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "AppInstallReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val packageName = intent.data?.schemeSpecificPart ?: return
        val action      = intent.action ?: return
        val nowMs       = System.currentTimeMillis()

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)

                when (action) {
                    Intent.ACTION_PACKAGE_ADDED -> {
                        Log.d(TAG, "PACKAGE_ADDED: $packageName")

                        val appName = resolveAppName(context, packageName)

                        // Preserve firstSeenAt if this is a reinstall.
                        val existing = db.appDirectoryDao().getByPackage(packageName)
                        db.appDirectoryDao().upsert(
                            AppDirectoryEntity(
                                packageName          = packageName,
                                appName              = appName,
                                firstSeenAt          = existing?.firstSeenAt ?: nowMs,
                                lastInstalledAt      = nowMs,
                                isCurrentlyInstalled = true
                            )
                        )

                        db.installHistoryDao().insert(
                            InstallHistoryEntity(
                                packageName = packageName,
                                eventType   = "INSTALL",
                                timestampMs = nowMs
                            )
                        )

                        Log.i(TAG, "Recorded INSTALL of \"$appName\" ($packageName)")
                    }

                    Intent.ACTION_PACKAGE_FULLY_REMOVED -> {
                        Log.d(TAG, "PACKAGE_FULLY_REMOVED: $packageName")

                        // Keep the AppDirectory row — this is the "ghost app" guarantee.
                        db.appDirectoryDao().markUninstalled(packageName)

                        db.installHistoryDao().insert(
                            InstallHistoryEntity(
                                packageName = packageName,
                                eventType   = "UNINSTALL",
                                timestampMs = nowMs
                            )
                        )

                        Log.i(TAG, "Recorded UNINSTALL of $packageName")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error processing $action for $packageName", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    /**
     * Tries to load the app label from PackageManager.
     * Falls back to the package name if the app is already gone (race condition
     * between the broadcast and the package being fully removed from disk).
     */
    private fun resolveAppName(context: Context, packageName: String): String {
        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            appInfo.loadLabel(pm).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            Log.w(TAG, "Could not resolve name for $packageName — using package name as fallback")
            packageName
        }
    }
}
