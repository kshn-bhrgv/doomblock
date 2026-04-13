package com.example.doomblock.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.example.doomblock.overlay.OverlayManager

/**
 * Accessibility Service — the "eyes" of DoomBlock.
 *
 * Responsibilities:
 *  1. Track which app is in the foreground via TYPE_WINDOW_STATE_CHANGED.
 *     - When Instagram becomes foreground → send ACTION_START to TimerForegroundService.
 *     - When Instagram loses foreground  → send ACTION_PAUSE to TimerForegroundService.
 *     - When Play Store loses foreground → auto-dismiss the Play Store warning overlay.
 *
 *  2. Scan Play Store UI nodes via TYPE_WINDOW_CONTENT_CHANGED (throttled).
 *     - If both "Instagram" text AND an "Install" button node are visible,
 *       show the OverlayManager.showPlayStoreWarningOverlay().
 */
class WindowTrackerService : AccessibilityService() {

    companion object {
        private const val TAG = "WindowTrackerService"
        const val PKG_INSTAGRAM  = "com.instagram.android"
        const val PKG_PLAY_STORE = "com.android.vending"

        // Minimum gap between consecutive Play Store node scans (ms).
        // TYPE_WINDOW_CONTENT_CHANGED can fire dozens of times per second.
        private const val SCAN_THROTTLE_MS = 2_000L
    }

    private var currentForegroundPkg = ""
    private var lastPlayStoreScanMs  = 0L

    // -------------------------------------------------------------------------
    // AccessibilityService lifecycle
    // -------------------------------------------------------------------------

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo.also { info ->
            info.eventTypes =
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            info.flags =
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            info.notificationTimeout = 100
        }
        Log.d(TAG, "WindowTrackerService connected")
    }

    override fun onInterrupt() {
        Log.d(TAG, "WindowTrackerService interrupted")
    }

    override fun onDestroy() {
        super.onDestroy()
        // Clean up any open overlays when the service is killed.
        OverlayManager.dismissAll(this)
        pauseInstagramTimer()
    }

    // -------------------------------------------------------------------------
    // Event handling
    // -------------------------------------------------------------------------

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val ev = event ?: return
        when (ev.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> handleWindowChange(ev)
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> handleContentChange(ev)
        }
    }

    /**
     * Fires when the active window (app) changes.
     * We ignore our own overlays and system UI to avoid spurious timer pauses.
     */
    private fun handleWindowChange(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString() ?: return

        // Ignore our own overlay windows and system UI decorations.
        if (pkg == packageName) return
        if (pkg == "com.android.systemui") return

        if (pkg == currentForegroundPkg) return   // no change
        val prevPkg = currentForegroundPkg
        currentForegroundPkg = pkg

        Log.d(TAG, "Foreground → $pkg (was $prevPkg)")

        // --- Instagram timer management ---
        when {
            prevPkg == PKG_INSTAGRAM && pkg != PKG_INSTAGRAM -> pauseInstagramTimer()
            pkg == PKG_INSTAGRAM -> startOrResumeInstagramTimer()
        }

        // --- Play Store warning dismissal ---
        if (prevPkg == PKG_PLAY_STORE && pkg != PKG_PLAY_STORE) {
            OverlayManager.dismissPlayStoreWarning(this)
        }
    }

    /**
     * Fires very frequently while the user scrolls / types.
     * Only act when we're in the Play Store and only once per throttle window.
     */
    private fun handleContentChange(event: AccessibilityEvent) {
        if (currentForegroundPkg != PKG_PLAY_STORE) return

        val now = System.currentTimeMillis()
        if (now - lastPlayStoreScanMs < SCAN_THROTTLE_MS) return
        lastPlayStoreScanMs = now

        scanForInstagramInstallButton()
    }

    // -------------------------------------------------------------------------
    // Play Store scan
    // -------------------------------------------------------------------------

    /**
     * Walks the Play Store's accessibility tree looking for an "Instagram" label
     * alongside an "Install" action button.  Both must be present to trigger the
     * warning — avoids false-positives from search results.
     */
    private fun scanForInstagramInstallButton() {
        if (OverlayManager.isWarningShowing) return

        val root = rootInActiveWindow ?: return
        try {
            @Suppress("DEPRECATION")
            val instagramNodes = root.findAccessibilityNodeInfosByText("Instagram")
            if (instagramNodes.isNullOrEmpty()) return

            @Suppress("DEPRECATION")
            val installNodes = root.findAccessibilityNodeInfosByText("Install")
            if (!installNodes.isNullOrEmpty()) {
                Log.d(TAG, "Instagram Install button detected in Play Store — showing warning")
                OverlayManager.showPlayStoreWarningOverlay(this)
            }
        } finally {
            @Suppress("DEPRECATION")
            root.recycle()
        }
    }

    // -------------------------------------------------------------------------
    // Timer control
    // -------------------------------------------------------------------------

    private fun startOrResumeInstagramTimer() {
        Log.d(TAG, "Instagram foreground — starting/resuming timer")
        val intent = Intent(this, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_START
        }
        startForegroundService(intent)
    }

    private fun pauseInstagramTimer() {
        Log.d(TAG, "Instagram background — pausing timer")
        val intent = Intent(this, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_PAUSE
        }
        startService(intent)
    }
}
