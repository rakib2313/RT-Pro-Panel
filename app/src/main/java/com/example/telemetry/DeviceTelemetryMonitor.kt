package com.example.telemetry

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.view.Choreographer
import android.view.Display
import com.example.data.DeviceTelemetrySnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

class DeviceTelemetryMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val displayManager =
        appContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    private val activityManager =
        appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    private val powerManager =
        appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager

    private val _snapshot = MutableStateFlow(collectDeviceSnapshot(appFps = 0, frameMs = 0f))
    val snapshot: StateFlow<DeviceTelemetrySnapshot> = _snapshot.asStateFlow()

    private var isMonitoring = false
    private var lastFrameNs = 0L
    private var frameCount = 0
    private var windowStartNs = 0L
    private var latestAppFps = 0
    private var latestFrameTimeMs = 0f

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isMonitoring) return

            if (lastFrameNs != 0L) {
                val deltaMs = (frameTimeNanos - lastFrameNs) / 1_000_000f
                latestFrameTimeMs = if (latestFrameTimeMs == 0f) {
                    deltaMs
                } else {
                    (latestFrameTimeMs * 0.8f) + (deltaMs * 0.2f)
                }
            }
            lastFrameNs = frameTimeNanos

            if (windowStartNs == 0L) {
                windowStartNs = frameTimeNanos
            }
            frameCount++
            val elapsedNs = frameTimeNanos - windowStartNs
            if (elapsedNs >= 500_000_000L) {
                latestAppFps = ((frameCount * 1_000_000_000.0) / elapsedNs).roundToInt()
                frameCount = 0
                windowStartNs = frameTimeNanos
                _snapshot.value = collectDeviceSnapshot(latestAppFps, latestFrameTimeMs)
            }

            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun start() {
        if (isMonitoring) return
        isMonitoring = true
        lastFrameNs = 0L
        windowStartNs = 0L
        frameCount = 0
        _snapshot.value = collectDeviceSnapshot(latestAppFps, latestFrameTimeMs)
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun stop() {
        isMonitoring = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    fun refreshNow() {
        _snapshot.value = collectDeviceSnapshot(latestAppFps, latestFrameTimeMs)
    }

    private fun collectDeviceSnapshot(appFps: Int, frameMs: Float): DeviceTelemetrySnapshot {
        val primaryDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val refreshHz = primaryDisplay?.refreshRate ?: 60f
        val supportedModes = primaryDisplay?.supportedModes
            ?.map { it.refreshRate.roundToInt() }
            ?.distinct()
            ?.sorted()
            ?: listOf(refreshHz.roundToInt())

        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val totalMb = memInfo.totalMem / (1024L * 1024L)

        val batteryIntent = appContext.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt() else -1
        val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = rawTemp / 10f

        val thermalLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when (powerManager?.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Nominal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light Warmth"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate Load"
                PowerManager.THERMAL_STATUS_SEVERE -> "High Thermal"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Throttled"
                else -> "Unavailable"
            }
        } else {
            "API < 29"
        }

        return DeviceTelemetrySnapshot(
            displayRefreshHz = refreshHz,
            supportedModesHz = supportedModes,
            appFrameRateFps = appFps,
            appFrameTimeMs = frameMs,
            availableRamMb = availMb,
            totalRamMb = totalMb,
            lowMemory = memInfo.lowMemory,
            batteryLevelPct = pct,
            batteryTempC = tempC,
            thermalStatusLabel = thermalLabel,
            deviceModel = Build.MODEL ?: "Android Device",
            manufacturer = Build.MANUFACTURER ?: "",
            androidRelease = Build.VERSION.RELEASE ?: "15",
            cpuCores = Runtime.getRuntime().availableProcessors()
        )
    }
}
