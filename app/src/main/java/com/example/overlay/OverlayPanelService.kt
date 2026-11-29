package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PanelPreferences
import com.example.data.PanelSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class OverlayPanelService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var settingsJob: Job? = null

    private lateinit var prefs: PanelPreferences
    private lateinit var windowManager: WindowManager

    private var reticleView: ReticleOverlayView? = null
    private var reticleParams: WindowManager.LayoutParams? = null
    private var isReticleAttached = false

    private var bubbleContainer: FloatingBubbleContainer? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var isBubbleAttached = false

    override fun onCreate() {
        super.onCreate()
        prefs = PanelPreferences.getInstance(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_OVERLAY) {
            prefs.setOverlayServiceActive(false)
            prefs.setOverlayExpanded(false)
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this) || !prefs.current().isLoggedIn) {
            prefs.setOverlayServiceActive(false)
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        startForegroundSafely()
        prefs.setOverlayServiceActive(true)
        attachOverlayViewsIfNeeded()
        observeSettings()

        return START_STICKY
    }

    private fun startForegroundSafely() {
        val notification = buildNotification(prefs.current())
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun observeSettings() {
        if (settingsJob != null) return
        settingsJob = serviceScope.launch {
            prefs.settings.collectLatest { settings ->
                if (!settings.isLoggedIn || !Settings.canDrawOverlays(this@OverlayPanelService)) {
                    prefs.setOverlayServiceActive(false)
                    stopSelfCleanly()
                    return@collectLatest
                }
                reticleView?.updateSettings(settings)
                bubbleContainer?.applySettings(settings)
                updateRefreshRateLabel()
                updateNotification(settings)
            }
        }
    }

    private fun attachOverlayViewsIfNeeded() {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        if (!isReticleAttached) {
            val view = reticleView ?: ReticleOverlayView(this).also { reticleView = it }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            reticleParams = params
            if (view.windowToken == null && !view.isAttachedToWindow) {
                runCatching {
                    windowManager.addView(view, params)
                    isReticleAttached = true
                }
            }
            view.updateSettings(prefs.current())
        }

        if (!isBubbleAttached) {
            val container = bubbleContainer ?: FloatingBubbleContainer(
                context = this,
                prefs = prefs,
                onDragDelta = { dx, dy -> moveBubbleBy(dx, dy) },
                onDragFinished = { saveBubbleCoords() },
                onToggleExpand = { expanded -> prefs.setOverlayExpanded(expanded) },
                onOpenMainApp = { launchMainActivity() },
                onStopOverlay = {
                    prefs.setOverlayServiceActive(false)
                    prefs.setOverlayExpanded(false)
                    stopSelfCleanly()
                }
            ).also { bubbleContainer = it }

            val saved = prefs.current()
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = saved.bubbleX
                y = saved.bubbleY
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            bubbleParams = params
            if (container.windowToken == null && !container.isAttachedToWindow) {
                runCatching {
                    windowManager.addView(container, params)
                    isBubbleAttached = true
                }
            }
            container.applySettings(saved)
            updateRefreshRateLabel()
        }
    }

    private fun moveBubbleBy(dx: Int, dy: Int) {
        val params = bubbleParams ?: return
        val container = bubbleContainer ?: return
        if (!isBubbleAttached) return

        val metrics = resources.displayMetrics
        val maxX = (metrics.widthPixels - container.width.coerceAtLeast(120)).coerceAtLeast(0)
        val maxY = (metrics.heightPixels - container.height.coerceAtLeast(120)).coerceAtLeast(0)

        params.x = (params.x + dx).coerceIn(0, maxX)
        params.y = (params.y + dy).coerceIn(0, maxY)
        runCatching {
            windowManager.updateViewLayout(container, params)
        }
    }

    private fun saveBubbleCoords() {
        val params = bubbleParams ?: return
        prefs.setBubblePosition(params.x, params.y)
    }

    private fun updateRefreshRateLabel() {
        val dm = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val hz = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate?.roundToInt() ?: 60
        bubbleContainer?.updateHudMetrics(hz, 0)
    }

    private fun launchMainActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    private fun detachOverlayViews() {
        if (isBubbleAttached) {
            bubbleContainer?.let { view ->
                runCatching { windowManager.removeViewImmediate(view) }
            }
            isBubbleAttached = false
        }
        if (isReticleAttached) {
            reticleView?.let { view ->
                runCatching { windowManager.removeViewImmediate(view) }
            }
            isReticleAttached = false
        }
    }

    private fun stopSelfCleanly() {
        detachOverlayViews()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        settingsJob?.cancel()
        settingsJob = null
        detachOverlayViews()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.overlay_channel_description)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(settings: PanelSettings): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val openPending = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, OverlayPanelService::class.java).apply {
            action = ACTION_STOP_OVERLAY
        }
        val stopPending = PendingIntent.getService(
            this,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusSummary = buildString {
            append("Crosshair: ")
            append(if (settings.crosshairEnabled) "ON" else "OFF")
            append("  •  FOV: ")
            append(if (settings.fovEnabled) "ON" else "OFF")
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(statusSummary)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(0, getString(R.string.overlay_notification_stop), stopPending)
            .build()
    }

    private fun updateNotification(settings: PanelSettings) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.notify(NOTIFICATION_ID, buildNotification(settings))
    }

    companion object {
        const val CHANNEL_ID = "rt_pro_panel_overlay_channel"
        const val NOTIFICATION_ID = 7071
        const val ACTION_STOP_OVERLAY = "com.example.overlay.ACTION_STOP_OVERLAY"

        fun start(context: Context) {
            val intent = Intent(context, OverlayPanelService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            PanelPreferences.getInstance(context).setOverlayServiceActive(false)
            PanelPreferences.getInstance(context).setOverlayExpanded(false)
            context.stopService(Intent(context, OverlayPanelService::class.java))
        }
    }
}
