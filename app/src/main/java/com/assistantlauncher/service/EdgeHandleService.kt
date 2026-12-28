package com.assistantlauncher.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import com.assistantlauncher.MainActivity
import com.assistantlauncher.R
import com.assistantlauncher.assistant.SearchEngine
import com.assistantlauncher.data.FastPrefs
import com.assistantlauncher.data.LandscapeSide
import com.assistantlauncher.ui.popup.SearchMaxOverlayHost
import kotlin.math.abs

/**
 * Optional Floating Edge Handle overlay service for summoning SearchMax from any app.
 *
 * - Margin = 0dp puts the visible pill at EXACTLY 0 pixels from the physical screen edge
 *   (aligned Gravity.START / Gravity.END inside the touch container, never centered!).
 * - Thickness (2..14dp) is completely independent of Height (40..120dp).
 */
class EdgeHandleService : Service() {

    private var windowManager: WindowManager? = null
    private var containerView: FrameLayout? = null
    private var pillView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private val handler = Handler(Looper.getMainLooper())

    private val fadeOutRunnable = Runnable {
        if (FastPrefs.isEdgeAmoledProtection(this)) {
            pillView?.animate()
                ?.alpha(0f)
                ?.setDuration(420L)
                ?.start()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        SearchEngine.warmCacheAsync(this, includeShortcuts = true, includeContacts = false)
        startForegroundSilent()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        attachHandle()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_REFRESH -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                if (containerView == null) {
                    attachHandle()
                } else {
                    applyConfigAndWake()
                }
            }
        }
        return START_STICKY
    }

    private fun startForegroundSilent() {
        val channelId = "searchmax_edge_handle"
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            channelId,
            getString(R.string.edge_notification_channel),
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }
        nm?.createNotificationChannel(channel)

        val openSettings = PendingIntent.getActivity(
            this,
            3001,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_search_max)
            .setContentTitle(getString(R.string.edge_notification_title))
            .setContentText(getString(R.string.edge_notification_text))
            .setContentIntent(openSettings)
            .setOngoing(true)
            .build()

        startForeground(3001, notification)
    }

    private fun attachHandle() {
        val density = resources.displayMetrics.density
        val side = FastPrefs.getEdgeSide(this)
        val heightDp = FastPrefs.getEdgeHeightDp(this)
        val thicknessDp = FastPrefs.getEdgeThicknessDp(this)
        val marginDp = FastPrefs.getEdgeMarginDp(this)

        val root = FrameLayout(this)
        val pill = View(this).apply {
            background = buildPillDrawable(side, marginDp, density)
            alpha = targetAwakeAlpha()
        }
        root.addView(pill, buildPillLayoutParams(side, heightDp, thicknessDp, marginDp, density))

        var downRawX = 0f
        var downRawY = 0f
        var triggered = false

        root.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    triggered = false
                    wakeHandle()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = abs(event.rawX - downRawX)
                    val dy = abs(event.rawY - downRawY)
                    if (!triggered && dx > 18 * density && dx > dy * 1.1f) {
                        triggered = true
                        openSearchPopup()
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!triggered) {
                        val dx = abs(event.rawX - downRawX)
                        val dy = abs(event.rawY - downRawY)
                        if (dx < 24 * density && dy < 24 * density) {
                            openSearchPopup()
                        }
                    }
                    scheduleFade()
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    scheduleFade()
                    true
                }
                else -> false
            }
        }

        val params = WindowManager.LayoutParams(
            computeTouchWidthPx(thicknessDp, marginDp, density),
            ((heightDp + 24) * density).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (side == LandscapeSide.LEFT) Gravity.START else Gravity.END) or Gravity.TOP
            x = 0 // Window always hugs the exact 0px screen bezel; pill margin controls visual offset!
            y = computeOffsetY()
        }

        containerView = root
        pillView = pill
        layoutParams = params

        runCatching { windowManager?.addView(root, params) }
        wakeHandle()
        scheduleFade()
    }

    private fun applyConfigAndWake() {
        val params = layoutParams ?: return
        val root = containerView ?: return
        val pill = pillView ?: return
        val density = resources.displayMetrics.density

        val side = FastPrefs.getEdgeSide(this)
        val heightDp = FastPrefs.getEdgeHeightDp(this)
        val thicknessDp = FastPrefs.getEdgeThicknessDp(this)
        val marginDp = FastPrefs.getEdgeMarginDp(this)

        params.width = computeTouchWidthPx(thicknessDp, marginDp, density)
        params.height = ((heightDp + 24) * density).toInt()
        params.gravity = (if (side == LandscapeSide.LEFT) Gravity.START else Gravity.END) or Gravity.TOP
        params.x = 0
        params.y = computeOffsetY()

        pill.background = buildPillDrawable(side, marginDp, density)
        pill.layoutParams = buildPillLayoutParams(side, heightDp, thicknessDp, marginDp, density)

        runCatching { windowManager?.updateViewLayout(root, params) }
        wakeHandle()
        scheduleFade()
    }

    private fun buildPillDrawable(side: LandscapeSide, marginDp: Int, density: Float): GradientDrawable {
        val r = 999f * density
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(0xFFE0E7FF.toInt())
            // At 0dp margin, keep outer edge flat flush against the screen bezel for a true 0px stick!
            cornerRadii = if (marginDp == 0) {
                if (side == LandscapeSide.LEFT) {
                    floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
                } else {
                    floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
                }
            } else {
                floatArrayOf(r, r, r, r, r, r, r, r)
            }
        }
    }

    private fun buildPillLayoutParams(
        side: LandscapeSide,
        heightDp: Int,
        thicknessDp: Int,
        marginDp: Int,
        density: Float
    ): FrameLayout.LayoutParams {
        val pillWidthPx = (thicknessDp * density).toInt().coerceAtLeast(2)
        val pillHeightPx = (heightDp * density).toInt()
        val marginPx = (marginDp * density).toInt()
        val grav = (if (side == LandscapeSide.LEFT) Gravity.START else Gravity.END) or Gravity.CENTER_VERTICAL
        return FrameLayout.LayoutParams(pillWidthPx, pillHeightPx, grav).apply {
            leftMargin = if (side == LandscapeSide.LEFT) marginPx else 0
            rightMargin = if (side == LandscapeSide.RIGHT) marginPx else 0
        }
    }

    private fun computeTouchWidthPx(thicknessDp: Int, marginDp: Int, density: Float): Int {
        val minTouch = (24 * density).toInt()
        val needed = ((thicknessDp + marginDp + 10) * density).toInt()
        return maxOf(minTouch, needed)
    }

    private fun targetAwakeAlpha(): Float =
        (FastPrefs.getEdgeOpacityPercent(this) / 100f).coerceIn(0.2f, 1f)

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Recompute Y offset immediately when switching between portrait and landscape
        // so e.g. top 30% stays at top 30% instead of drifting into the bottom half.
        handler.post {
            if (containerView != null && layoutParams != null) {
                applyConfigAndWake()
            }
        }
    }

    private fun computeOffsetY(): Int {
        val density = resources.displayMetrics.density
        val heightDp = FastPrefs.getEdgeHeightDp(this)
        val touchHeightPx = ((heightDp + 24) * density).toInt()
        val screenH = windowManager?.currentWindowMetrics?.bounds?.height()
            ?.takeIf { it > 0 }
            ?: resources.displayMetrics.heightPixels
        val pct = FastPrefs.getEdgePositionPercent(this) / 100f
        val maxY = (screenH - touchHeightPx).coerceAtLeast(0)
        return (screenH * pct).toInt().coerceIn(0, maxY)
    }

    private fun wakeHandle() {
        handler.removeCallbacks(fadeOutRunnable)
        pillView?.animate()?.alpha(targetAwakeAlpha())?.setDuration(140L)?.start()
    }

    private fun scheduleFade() {
        handler.removeCallbacks(fadeOutRunnable)
        if (FastPrefs.isEdgeAmoledProtection(this)) {
            val delayMs = FastPrefs.getEdgeFadeMinutes(this) * 60_000L
            handler.postDelayed(fadeOutRunnable, delayMs)
        } else {
            pillView?.alpha = targetAwakeAlpha()
        }
    }

    private fun openSearchPopup() {
        SearchMaxOverlayHost.show(this)
    }

    override fun onDestroy() {
        handler.removeCallbacks(fadeOutRunnable)
        containerView?.let { runCatching { windowManager?.removeView(it) } }
        containerView = null
        pillView = null
        layoutParams = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_REFRESH = "com.searchmax.edge.REFRESH"
        const val ACTION_STOP = "com.searchmax.edge.STOP"

        fun sync(context: Context, enabled: Boolean) {
            val intent = Intent(context, EdgeHandleService::class.java)
            if (enabled && Settings.canDrawOverlays(context)) {
                intent.action = ACTION_REFRESH
                context.startForegroundService(intent)
            } else {
                context.stopService(intent)
            }
        }
    }
}
