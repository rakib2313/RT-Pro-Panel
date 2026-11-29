package com.example.ui

import android.app.Application
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AimDifficulty
import com.example.data.AuthorizedPlayerCoord
import com.example.data.AuthorizedTelemetryPacket
import com.example.data.CrosshairStyle
import com.example.data.DeviceTelemetrySnapshot
import com.example.data.PanelPreferences
import com.example.data.PanelSettings
import com.example.overlay.OverlayPanelService
import com.example.telemetry.DeviceTelemetryMonitor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.roundToInt
import kotlin.random.Random

enum class AppTab(val label: String) {
    PANEL("Panel"),
    AIM_LAB("Aim Lab"),
    TELEMETRY("Perf HUD"),
    AUTHORIZED_API("Telemetry API")
}

data class AuthUiState(
    val keyInput: String = "",
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val showGetKeyDialog: Boolean = false,
    val generatedTrialKey: String = ""
)

data class AimTarget(
    val id: Int,
    val normX: Float,
    val normY: Float,
    val spawnedAtMs: Long
)

data class AimLabUiState(
    val difficulty: AimDifficulty = AimDifficulty.STANDARD,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val secondsRemaining: Int = AimDifficulty.STANDARD.durationSeconds,
    val hits: Int = 0,
    val misses: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val totalReactionMs: Long = 0L,
    val lastReactionMs: Long = 0L,
    val currentTarget: AimTarget? = null
) {
    val totalShots: Int get() = hits + misses
    val accuracyPct: Float get() = if (totalShots == 0) 0f else (hits * 100f) / totalShots
    val avgReactionMs: Long get() = if (hits == 0) 0L else totalReactionMs / hits
    val score: Int get() = (hits * 100) + (bestStreak * 25) - (misses * 15)
}

data class AuthorizedTelemetryUiState(
    val endpointUrl: String = "",
    val payloadInput: String = "",
    val activePacket: AuthorizedTelemetryPacket? = null,
    val statusNote: String = "Awaiting authorized telemetry feed. No coordinates are generated locally.",
    val isError: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PanelPreferences.getInstance(application)
    private val telemetryMonitor = DeviceTelemetryMonitor(application)

    val settings: StateFlow<PanelSettings> = prefs.settings
    val telemetry: StateFlow<DeviceTelemetrySnapshot> = telemetryMonitor.snapshot

    private val _selectedTab = MutableStateFlow(AppTab.PANEL)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _canDrawOverlays = MutableStateFlow(checkOverlayPermission())
    val canDrawOverlays: StateFlow<Boolean> = _canDrawOverlays.asStateFlow()

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _aimState = MutableStateFlow(AimLabUiState())
    val aimState: StateFlow<AimLabUiState> = _aimState.asStateFlow()

    private val _authorizedTelemetryState = MutableStateFlow(AuthorizedTelemetryUiState())
    val authorizedTelemetryState: StateFlow<AuthorizedTelemetryUiState> =
        _authorizedTelemetryState.asStateFlow()

    private var aimTimerJob: Job? = null

    init {
        telemetryMonitor.start()
        if (prefs.current().isLoggedIn &&
            prefs.current().overlayServiceActive &&
            checkOverlayPermission()
        ) {
            OverlayPanelService.start(getApplication())
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun refreshOverlayPermission() {
        val granted = checkOverlayPermission()
        _canDrawOverlays.value = granted
        if (!granted && prefs.current().overlayServiceActive) {
            OverlayPanelService.stop(getApplication())
        }
    }

    private fun checkOverlayPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(getApplication())
        } else {
            true
        }
    }

    // --- VIP Login ---

    fun onKeyInputChanged(value: String) {
        _authState.update { it.copy(keyInput = value, statusMessage = null, isError = false) }
    }

    fun openGetKeyDialog() {
        val generated = PanelPreferences.generateLocalTrialKey()
        _authState.update {
            it.copy(
                showGetKeyDialog = true,
                generatedTrialKey = generated
            )
        }
    }

    fun dismissGetKeyDialog() {
        _authState.update { it.copy(showGetKeyDialog = false) }
    }

    fun applyGeneratedKeyToInput() {
        val key = _authState.value.generatedTrialKey
        _authState.update {
            it.copy(
                keyInput = key,
                showGetKeyDialog = false,
                statusMessage = "Local trial key autofilled. Tap ACTIVATE VIP to unlock.",
                isError = false
            )
        }
    }

    fun submitVipKey() {
        val result = prefs.validateAndLogin(_authState.value.keyInput)
        _authState.update {
            it.copy(
                statusMessage = result.message,
                isError = !result.success
            )
        }
    }

    fun logout() {
        stopAimDrill()
        OverlayPanelService.stop(getApplication())
        prefs.logout()
        _selectedTab.value = AppTab.PANEL
        _authState.value = AuthUiState(
            statusMessage = "Session cleared. Enter an activation key to continue.",
            isError = false
        )
    }

    // --- Overlay Service & Settings ---

    fun toggleOverlayService(enable: Boolean) {
        if (!checkOverlayPermission()) {
            _canDrawOverlays.value = false
            prefs.setOverlayServiceActive(false)
            return
        }
        if (enable) {
            prefs.setOverlayServiceActive(true)
            OverlayPanelService.start(getApplication())
        } else {
            OverlayPanelService.stop(getApplication())
        }
    }

    fun setMiniHudEnabled(enabled: Boolean) = prefs.setMiniHudEnabled(enabled)
    fun setCrosshairEnabled(enabled: Boolean) = prefs.setCrosshairEnabled(enabled)
    fun setCrosshairStyle(style: CrosshairStyle) = prefs.setCrosshairStyle(style)
    fun setCrosshairSize(size: Float) = prefs.setCrosshairSizeDp(size)
    fun setCrosshairThickness(thickness: Float) = prefs.setCrosshairThicknessDp(thickness)
    fun setCrosshairGap(gap: Float) = prefs.setCrosshairGapDp(gap)
    fun setCrosshairColor(argb: Int) = prefs.setCrosshairColor(argb)
    fun setCrosshairOpacity(opacity: Float) = prefs.setCrosshairOpacity(opacity)

    fun setFovEnabled(enabled: Boolean) = prefs.setFovEnabled(enabled)
    fun setFovRadius(radius: Float) = prefs.setFovRadiusDp(radius)
    fun setFovStroke(stroke: Float) = prefs.setFovStrokeDp(stroke)
    fun setFovColor(argb: Int) = prefs.setFovColor(argb)
    fun setFovOpacity(opacity: Float) = prefs.setFovOpacity(opacity)
    fun setFovDashed(dashed: Boolean) = prefs.setFovDashed(dashed)

    // --- Telemetry ---

    fun refreshTelemetry() {
        telemetryMonitor.refreshNow()
    }

    // --- Aim Training Arena ---

    fun selectAimDifficulty(difficulty: AimDifficulty) {
        if (_aimState.value.isRunning) return
        _aimState.value = AimLabUiState(
            difficulty = difficulty,
            secondsRemaining = difficulty.durationSeconds
        )
    }

    fun startAimDrill() {
        aimTimerJob?.cancel()
        val diff = _aimState.value.difficulty
        _aimState.value = AimLabUiState(
            difficulty = diff,
            isRunning = true,
            isFinished = false,
            secondsRemaining = diff.durationSeconds,
            currentTarget = spawnTarget(1)
        )
        aimTimerJob = viewModelScope.launch {
            while (_aimState.value.secondsRemaining > 0 && _aimState.value.isRunning) {
                delay(1_000L)
                val nextSec = _aimState.value.secondsRemaining - 1
                if (nextSec <= 0) {
                    finishAimDrill()
                } else {
                    _aimState.update { it.copy(secondsRemaining = nextSec) }
                }
            }
        }
    }

    fun stopAimDrill() {
        aimTimerJob?.cancel()
        aimTimerJob = null
        val diff = _aimState.value.difficulty
        _aimState.value = AimLabUiState(
            difficulty = diff,
            isRunning = false,
            isFinished = false,
            secondsRemaining = diff.durationSeconds
        )
    }

    fun registerAimHit() {
        val state = _aimState.value
        if (!state.isRunning) return
        val now = System.currentTimeMillis()
        val reaction = state.currentTarget?.let { (now - it.spawnedAtMs).coerceAtLeast(1L) } ?: 0L
        val nextHits = state.hits + 1
        val nextStreak = state.streak + 1
        val nextBestStreak = maxOf(state.bestStreak, nextStreak)
        val nextId = (state.currentTarget?.id ?: 0) + 1
        _aimState.value = state.copy(
            hits = nextHits,
            streak = nextStreak,
            bestStreak = nextBestStreak,
            totalReactionMs = state.totalReactionMs + reaction,
            lastReactionMs = reaction,
            currentTarget = spawnTarget(nextId)
        )
    }

    fun registerAimMiss() {
        val state = _aimState.value
        if (!state.isRunning) return
        _aimState.value = state.copy(
            misses = state.misses + 1,
            streak = 0
        )
    }

    private fun finishAimDrill() {
        aimTimerJob?.cancel()
        aimTimerJob = null
        val finalState = _aimState.value.copy(
            isRunning = false,
            isFinished = true,
            secondsRemaining = 0,
            currentTarget = null
        )
        _aimState.value = finalState
        if (finalState.totalShots > 0) {
            prefs.recordAimSession(
                score = finalState.score.coerceAtLeast(0),
                accuracyPct = finalState.accuracyPct,
                avgReactionMs = finalState.avgReactionMs
            )
        }
    }

    private fun spawnTarget(id: Int): AimTarget {
        val x = 0.14f + Random.nextFloat() * 0.72f
        val y = 0.14f + Random.nextFloat() * 0.72f
        return AimTarget(id = id, normX = x, normY = y, spawnedAtMs = System.currentTimeMillis())
    }

    // --- Authorized Game Telemetry Interface ---

    fun onEndpointUrlChanged(url: String) {
        _authorizedTelemetryState.update { it.copy(endpointUrl = url) }
    }

    fun onTelemetryPayloadChanged(json: String) {
        _authorizedTelemetryState.update { it.copy(payloadInput = json, isError = false) }
    }

    fun loadAuthorizedSchemaExample() {
        val sampleJson = """
            {
              "match_id": "TOURNAMENT-OBSERVER-04",
              "authorized_provider": "Official Tournament Spectator API",
              "authorized_signature": true,
              "timestamp_ms": ${System.currentTimeMillis()},
              "players": [
                {"callsign": "ALPHA-1", "team": "SQUAD A", "x": 0.34, "y": 0.42, "distance_m": 48.5},
                {"callsign": "BRAVO-2", "team": "SQUAD B", "x": 0.68, "y": 0.59, "distance_m": 72.0}
              ]
            }
        """.trimIndent()
        _authorizedTelemetryState.update {
            it.copy(
                payloadInput = sampleJson,
                statusNote = "Authorized observer schema loaded. Tap VALIDATE & RENDER to parse.",
                isError = false
            )
        }
    }

    fun parseAuthorizedTelemetryPayload() {
        val raw = _authorizedTelemetryState.value.payloadInput.trim()
        if (raw.isEmpty()) {
            _authorizedTelemetryState.update {
                it.copy(
                    activePacket = null,
                    statusNote = "No telemetry JSON supplied. Feed remains empty.",
                    isError = true
                )
            }
            return
        }

        runCatching {
            val root = JSONObject(raw)
            val isAuthorized = root.optBoolean("authorized_signature", false)
            val provider = root.optString("authorized_provider", "").trim()
            if (!isAuthorized || provider.isEmpty()) {
                _authorizedTelemetryState.update {
                    it.copy(
                        activePacket = null,
                        statusNote = "Rejected: Telemetry lacks authorized_signature=true or authorized_provider.",
                        isError = true
                    )
                }
                return
            }

            val matchId = root.optString("match_id", "UNKNOWN")
            val timestamp = root.optLong("timestamp_ms", System.currentTimeMillis())
            val arr = root.optJSONArray("players")
            val coords = mutableListOf<AuthorizedPlayerCoord>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    coords.add(
                        AuthorizedPlayerCoord(
                            callsign = item.optString("callsign", "UNIT-${i + 1}"),
                            team = item.optString("team", "OBS"),
                            normX = item.optDouble("x", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                            normY = item.optDouble("y", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                            distanceMeters = item.optDouble("distance_m", 0.0).toFloat()
                        )
                    )
                }
            }
            val packet = AuthorizedTelemetryPacket(
                matchId = matchId,
                providerName = provider,
                timestampMs = timestamp,
                isAuthorizedSignature = true,
                coordinates = coords
            )
            _authorizedTelemetryState.update {
                it.copy(
                    activePacket = packet,
                    statusNote = "Verified ${coords.size} authorized coordinate(s) from $provider.",
                    isError = false
                )
            }
        }.onFailure { err ->
            _authorizedTelemetryState.update {
                it.copy(
                    activePacket = null,
                    statusNote = "Invalid telemetry JSON: ${err.localizedMessage ?: "Parse error"}",
                    isError = true
                )
            }
        }
    }

    fun clearAuthorizedTelemetry() {
        _authorizedTelemetryState.update {
            it.copy(
                activePacket = null,
                payloadInput = "",
                statusNote = "Telemetry cleared. Awaiting authorized data source.",
                isError = false
            )
        }
    }

    override fun onCleared() {
        aimTimerJob?.cancel()
        telemetryMonitor.stop()
        super.onCleared()
    }
}
