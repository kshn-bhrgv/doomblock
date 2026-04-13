package com.example.doomblock.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView

/**
 * Manages WindowManager overlays drawn on top of all other apps.
 * Requires SYSTEM_ALERT_WINDOW permission (granted manually by the user).
 *
 * Two overlay types:
 *  1. Interrupt overlay  — full-screen block when Instagram 10-min timer fires.
 *  2. Play Store warning — top-of-screen banner when Instagram "Install" button is detected.
 *
 * All WindowManager calls are marshalled to the main thread internally, so
 * callers (including background coroutines) are safe to call these methods freely.
 */
object OverlayManager {

    private val mainHandler = Handler(Looper.getMainLooper())

    var isInterruptShowing = false
        private set
    var isWarningShowing = false
        private set

    private var interruptView: FrameLayout? = null
    private var warningView: LinearLayout? = null

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Show the full-screen "take a break" overlay. The timer resets after this
     * is called; the user must press the button to dismiss.
     */
    fun showInterruptOverlay(context: Context) {
        mainHandler.post {
            val canDraw = Settings.canDrawOverlays(context)
            Log.d("OverlayManager", "showInterruptOverlay: canDrawOverlays=$canDraw isShowing=$isInterruptShowing")
            if (!canDraw) return@post
            if (isInterruptShowing) return@post

            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
            }

            val view = buildInterruptView(context) {
                mainHandler.post {
                    interruptView?.let { runCatching { wm.removeView(it) } }
                    interruptView = null
                    isInterruptShowing = false
                }
            }

            interruptView = view
            isInterruptShowing = true
            try {
                wm.addView(view, params)
                Log.d("OverlayManager", "Interrupt overlay added to WindowManager successfully")
            } catch (e: Exception) {
                Log.e("OverlayManager", "Failed to add interrupt overlay", e)
                interruptView = null
                isInterruptShowing = false
            }
        }
    }

    /**
     * Show the Play Store warning banner at the top of the screen.
     * Auto-dismisses when the user taps "Dismiss" or leaves the Play Store.
     */
    fun showPlayStoreWarningOverlay(context: Context) {
        mainHandler.post {
            if (!Settings.canDrawOverlays(context)) return@post
            if (isWarningShowing) return@post

            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                // FLAG_NOT_TOUCH_MODAL lets touches below the banner reach the Play Store
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
            }

            val view = buildWarningView(context) {
                mainHandler.post {
                    warningView?.let { runCatching { wm.removeView(it) } }
                    warningView = null
                    isWarningShowing = false
                }
            }

            warningView = view
            isWarningShowing = true
            wm.addView(view, params)
        }
    }

    /** Called by WindowTrackerService when the user leaves the Play Store. */
    fun dismissPlayStoreWarning(context: Context) {
        mainHandler.post {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            warningView?.let { runCatching { wm.removeView(it) } }
            warningView = null
            isWarningShowing = false
        }
    }

    /** Tear down all active overlays (e.g. when the service is destroyed). */
    fun dismissAll(context: Context) {
        mainHandler.post {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            interruptView?.let { runCatching { wm.removeView(it) } }
            warningView?.let { runCatching { wm.removeView(it) } }
            interruptView = null
            warningView = null
            isInterruptShowing = false
            isWarningShowing = false
        }
    }

    // -------------------------------------------------------------------------
    // View builders (programmatic layouts — no XML inflation needed)
    // -------------------------------------------------------------------------

    private fun buildInterruptView(context: Context, onDismiss: () -> Unit): FrameLayout {
        return FrameLayout(context).apply {
            setBackgroundColor(Color.argb(238, 8, 8, 8))

            val content = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                val hPad = dp(context, 36)
                setPadding(hPad, 0, hPad, 0)

                addView(TextView(context).apply {
                    text = "\u23F0  Instagram Limit Reached"
                    setTextColor(Color.WHITE)
                    textSize = 22f
                    gravity = Gravity.CENTER
                    typeface = Typeface.DEFAULT_BOLD
                }, lp())

                addView(Space(context), spaceLp(context, 20))

                addView(TextView(context).apply {
                    text = "You\u2019ve been scrolling for 10 minutes.\n" +
                            "Put the phone down and take a real break."
                    setTextColor(Color.LTGRAY)
                    textSize = 15f
                    gravity = Gravity.CENTER
                    setLineSpacing(0f, 1.5f)
                }, lp())

                addView(Space(context), spaceLp(context, 48))

                addView(Button(context).apply {
                    text = "OK, I\u2019ll take a break"
                    setBackgroundColor(Color.rgb(56, 142, 60))   // Material green 700
                    setTextColor(Color.WHITE)
                    textSize = 14f
                    isAllCaps = false
                    setOnClickListener { onDismiss() }
                }, lp())
            }

            addView(
                content,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                ).apply { gravity = Gravity.CENTER }
            )
        }
    }

    private fun buildWarningView(context: Context, onDismiss: () -> Unit): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(230, 81, 0))   // deep orange
            val pad = dp(context, 16)
            setPadding(pad, dp(context, 24), pad, pad)   // extra top for status bar

            addView(TextView(context).apply {
                text = "\u26A0\uFE0F  DoomBlock Warning"
                setTextColor(Color.WHITE)
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
            }, lp())

            addView(Space(context), spaceLp(context, 6))

            addView(TextView(context).apply {
                text = "You\u2019re about to install Instagram.\n" +
                        "Is this really what you want to do?"
                setTextColor(Color.WHITE)
                textSize = 13f
                setLineSpacing(0f, 1.4f)
            }, lp())

            addView(Space(context), spaceLp(context, 8))

            addView(Button(context).apply {
                text = "Dismiss warning"
                setBackgroundColor(Color.TRANSPARENT)
                setTextColor(Color.WHITE)
                textSize = 13f
                isAllCaps = false
                setOnClickListener { onDismiss() }
            }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.END })
        }
    }

    // -------------------------------------------------------------------------
    // Layout helpers
    // -------------------------------------------------------------------------

    private fun dp(context: Context, dp: Int) =
        (dp * context.resources.displayMetrics.density).toInt()

    private fun lp() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun spaceLp(context: Context, dp: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        dp(context, dp)
    )
}
