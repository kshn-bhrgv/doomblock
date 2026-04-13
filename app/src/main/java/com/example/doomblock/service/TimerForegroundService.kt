package com.example.doomblock.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.doomblock.overlay.OverlayManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Foreground Service that runs the Instagram 10-minute interrupt timer.
 *
 * Lifecycle:
 *  - Started by WindowTrackerService when Instagram becomes foreground.
 *  - ACTION_START → begin counting / resume from last saved elapsed time.
 *  - ACTION_PAUSE → snapshot elapsed time, cancel coroutine (keeps service alive).
 *  - ACTION_STOP  → stop the service entirely (called on app exit / service destroy).
 *
 * At INTERRUPT_INTERVAL_MS (10 min) the accumulated foreground time fires
 * OverlayManager.showInterruptOverlay() and the timer resets to zero.
 *
 * The notification updates every NOTIFICATION_UPDATE_INTERVAL_S seconds to
 * show remaining time, keeping battery impact minimal.
 */
class TimerForegroundService : Service() {

    companion object {
        private const val TAG = "TimerForegroundService"
        private const val CHANNEL_ID      = "doomblock_timer_channel"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.example.doomblock.action.START_TIMER"
        const val ACTION_PAUSE = "com.example.doomblock.action.PAUSE_TIMER"
        const val ACTION_STOP  = "com.example.doomblock.action.STOP_TIMER"

        /** Fire the interrupt overlay after this many milliseconds of Instagram foreground time. */
        const val INTERRUPT_INTERVAL_MS = 10 * 60 * 1000L   // 10 minutes

        /** How often the persistent notification text is refreshed (in seconds). */
        private const val NOTIFICATION_UPDATE_INTERVAL_S = 10L
    }

    // Coroutine scope tied to the service lifetime.
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var timerJob: Job? = null

    /** Milliseconds of Instagram foreground time accumulated so far in this "session".
     *  Persists across PAUSE/START cycles so leaving Instagram briefly doesn't reset the timer. */
    private var accumulatedMs = 0L

    /** Wall-clock time at which the current active counting period began. */
    private var sessionStartMs = 0L

    // -------------------------------------------------------------------------
    // Service lifecycle
    // -------------------------------------------------------------------------

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(remainingText(0L)))
        Log.d(TAG, "TimerForegroundService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTimer()
            ACTION_PAUSE -> pauseTimer()
            ACTION_STOP  -> stopSelf()
            else         -> { /* initial start with no action — do nothing extra */ }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        timerJob?.cancel()
        Log.d(TAG, "TimerForegroundService destroyed (accumulatedMs=$accumulatedMs)")
        super.onDestroy()
    }

    // -------------------------------------------------------------------------
    // Timer logic
    // -------------------------------------------------------------------------

    private fun startTimer() {
        if (timerJob?.isActive == true) return   // already ticking

        sessionStartMs = System.currentTimeMillis()
        Log.d(TAG, "Timer started (accumulated=${accumulatedMs}ms)")

        timerJob = serviceScope.launch {
            var ticksSinceNotifUpdate = 0

            while (true) {
                delay(1_000)
                ticksSinceNotifUpdate++

                val totalElapsedMs = accumulatedMs + (System.currentTimeMillis() - sessionStartMs)

                // Refresh the notification every N seconds to save CPU.
                if (ticksSinceNotifUpdate >= NOTIFICATION_UPDATE_INTERVAL_S) {
                    ticksSinceNotifUpdate = 0
                    updateNotification(totalElapsedMs)
                }

                if (totalElapsedMs >= INTERRUPT_INTERVAL_MS) {
                    Log.d(TAG, "10-minute threshold reached — showing interrupt overlay")
                    // Reset timer so the next 10-min cycle starts immediately.
                    accumulatedMs = 0L
                    sessionStartMs = System.currentTimeMillis()
                    updateNotification(0L)
                    OverlayManager.showInterruptOverlay(this@TimerForegroundService)
                }
            }
        }
    }

    private fun pauseTimer() {
        if (timerJob?.isActive == true) {
            accumulatedMs += System.currentTimeMillis() - sessionStartMs
            timerJob?.cancel()
            timerJob = null
            Log.d(TAG, "Timer paused (accumulated=${accumulatedMs}ms)")
            updateNotification(accumulatedMs)
        }
    }

    // -------------------------------------------------------------------------
    // Notification helpers
    // -------------------------------------------------------------------------

    private fun updateNotification(elapsedMs: Long) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(remainingText(elapsedMs)))
    }

    private fun buildNotification(text: String) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("DoomBlock — Instagram timer")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .setSilent(true)
            .build()

    private fun remainingText(elapsedMs: Long): String {
        val remainingMs = (INTERRUPT_INTERVAL_MS - elapsedMs).coerceAtLeast(0L)
        val totalSec    = remainingMs / 1_000
        val min         = totalSec / 60
        val sec         = totalSec % 60
        return "Break reminder in %d:%02d".format(min, sec)
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "DoomBlock Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows while DoomBlock monitors your Instagram usage"
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
