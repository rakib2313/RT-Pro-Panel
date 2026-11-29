package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.SecureRandom

class PanelPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readAll())
    val settings: StateFlow<PanelSettings> = _settings.asStateFlow()

    private val changeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = readAll()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(changeListener)
    }

    fun current(): PanelSettings = _settings.value

    private fun readAll(): PanelSettings {
        val styleOrdinal = prefs.getInt(KEY_CROSSHAIR_STYLE, CrosshairStyle.OPEN_CROSS.ordinal)
        val style = CrosshairStyle.entries.getOrElse(styleOrdinal) { CrosshairStyle.OPEN_CROSS }
        return PanelSettings(
            isLoggedIn = prefs.getBoolean(KEY_LOGGED_IN, false),
            activeKeyMasked = prefs.getString(KEY_ACTIVE_KEY_MASKED, "") ?: "",
            loginTimestamp = prefs.getLong(KEY_LOGIN_TIMESTAMP, 0L),
            overlayServiceActive = prefs.getBoolean(KEY_OVERLAY_ACTIVE, false),
            overlayExpanded = prefs.getBoolean(KEY_OVERLAY_EXPANDED, false),
            miniHudEnabled = prefs.getBoolean(KEY_MINI_HUD, true),
            bubbleX = prefs.getInt(KEY_BUBBLE_X, 24),
            bubbleY = prefs.getInt(KEY_BUBBLE_Y, 260),
            crosshairEnabled = prefs.getBoolean(KEY_CROSSHAIR_ENABLED, false),
            crosshairStyle = style,
            crosshairSizeDp = prefs.getFloat(KEY_CROSSHAIR_SIZE, 28f).coerceIn(12f, 64f),
            crosshairThicknessDp = prefs.getFloat(KEY_CROSSHAIR_THICKNESS, 2.5f).coerceIn(1.5f, 6f),
            crosshairGapDp = prefs.getFloat(KEY_CROSSHAIR_GAP, 6f).coerceIn(2f, 16f),
            crosshairColorArgb = prefs.getInt(KEY_CROSSHAIR_COLOR, NeonPalette.options[0].argb),
            crosshairOpacity = prefs.getFloat(KEY_CROSSHAIR_OPACITY, 0.95f).coerceIn(0.3f, 1.0f),
            fovEnabled = prefs.getBoolean(KEY_FOV_ENABLED, false),
            fovRadiusDp = prefs.getFloat(KEY_FOV_RADIUS, 92f).coerceIn(40f, 180f),
            fovStrokeDp = prefs.getFloat(KEY_FOV_STROKE, 2.0f).coerceIn(1.0f, 5.0f),
            fovColorArgb = prefs.getInt(KEY_FOV_COLOR, NeonPalette.options[1].argb),
            fovOpacity = prefs.getFloat(KEY_FOV_OPACITY, 0.78f).coerceIn(0.2f, 1.0f),
            fovDashed = prefs.getBoolean(KEY_FOV_DASHED, true),
            aimBestScore = prefs.getInt(KEY_AIM_BEST_SCORE, 0),
            aimBestAccuracy = prefs.getFloat(KEY_AIM_BEST_ACCURACY, 0f),
            aimBestReactionMs = prefs.getLong(KEY_AIM_BEST_REACTION, 0L),
            aimSessionsCompleted = prefs.getInt(KEY_AIM_SESSIONS, 0)
        )
    }

    fun validateAndLogin(rawKey: String): KeyValidationResult {
        val normalized = rawKey.trim().uppercase()
        if (normalized.isEmpty()) {
            return KeyValidationResult(false, "Please enter an activation key.")
        }
        if (!isValidOfflineKey(normalized)) {
            return KeyValidationResult(
                false,
                "Invalid key format or checksum. Use GET KEY to generate a valid local key."
            )
        }
        val masked = maskKey(normalized)
        prefs.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putString(KEY_ACTIVE_KEY_MASKED, masked)
            .putInt(KEY_ACTIVE_KEY_HASH, normalized.hashCode())
            .putLong(KEY_LOGIN_TIMESTAMP, System.currentTimeMillis())
            .apply()
        return KeyValidationResult(true, "VIP Access Granted ($masked)")
    }

    fun logout() {
        prefs.edit()
            .putBoolean(KEY_LOGGED_IN, false)
            .putString(KEY_ACTIVE_KEY_MASKED, "")
            .remove(KEY_ACTIVE_KEY_HASH)
            .putLong(KEY_LOGIN_TIMESTAMP, 0L)
            .putBoolean(KEY_OVERLAY_ACTIVE, false)
            .putBoolean(KEY_OVERLAY_EXPANDED, false)
            .apply()
    }

    fun setOverlayServiceActive(active: Boolean) {
        prefs.edit().putBoolean(KEY_OVERLAY_ACTIVE, active).apply()
    }

    fun setOverlayExpanded(expanded: Boolean) {
        prefs.edit().putBoolean(KEY_OVERLAY_EXPANDED, expanded).apply()
    }

    fun setMiniHudEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MINI_HUD, enabled).apply()
    }

    fun setBubblePosition(x: Int, y: Int) {
        prefs.edit()
            .putInt(KEY_BUBBLE_X, x)
            .putInt(KEY_BUBBLE_Y, y)
            .apply()
    }

    fun setCrosshairEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CROSSHAIR_ENABLED, enabled).apply()
    }

    fun setCrosshairStyle(style: CrosshairStyle) {
        prefs.edit().putInt(KEY_CROSSHAIR_STYLE, style.ordinal).apply()
    }

    fun setCrosshairSizeDp(size: Float) {
        prefs.edit().putFloat(KEY_CROSSHAIR_SIZE, size.coerceIn(12f, 64f)).apply()
    }

    fun setCrosshairThicknessDp(thickness: Float) {
        prefs.edit().putFloat(KEY_CROSSHAIR_THICKNESS, thickness.coerceIn(1.5f, 6f)).apply()
    }

    fun setCrosshairGapDp(gap: Float) {
        prefs.edit().putFloat(KEY_CROSSHAIR_GAP, gap.coerceIn(2f, 16f)).apply()
    }

    fun setCrosshairColor(argb: Int) {
        prefs.edit().putInt(KEY_CROSSHAIR_COLOR, argb).apply()
    }

    fun setCrosshairOpacity(opacity: Float) {
        prefs.edit().putFloat(KEY_CROSSHAIR_OPACITY, opacity.coerceIn(0.3f, 1.0f)).apply()
    }

    fun setFovEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FOV_ENABLED, enabled).apply()
    }

    fun setFovRadiusDp(radius: Float) {
        prefs.edit().putFloat(KEY_FOV_RADIUS, radius.coerceIn(40f, 180f)).apply()
    }

    fun setFovStrokeDp(stroke: Float) {
        prefs.edit().putFloat(KEY_FOV_STROKE, stroke.coerceIn(1.0f, 5.0f)).apply()
    }

    fun setFovColor(argb: Int) {
        prefs.edit().putInt(KEY_FOV_COLOR, argb).apply()
    }

    fun setFovOpacity(opacity: Float) {
        prefs.edit().putFloat(KEY_FOV_OPACITY, opacity.coerceIn(0.2f, 1.0f)).apply()
    }

    fun setFovDashed(dashed: Boolean) {
        prefs.edit().putBoolean(KEY_FOV_DASHED, dashed).apply()
    }

    fun recordAimSession(score: Int, accuracyPct: Float, avgReactionMs: Long) {
        val current = current()
        val newBestScore = maxOf(current.aimBestScore, score)
        val newBestAcc = maxOf(current.aimBestAccuracy, accuracyPct)
        val newBestReaction = when {
            avgReactionMs <= 0L -> current.aimBestReactionMs
            current.aimBestReactionMs <= 0L -> avgReactionMs
            else -> minOf(current.aimBestReactionMs, avgReactionMs)
        }
        prefs.edit()
            .putInt(KEY_AIM_BEST_SCORE, newBestScore)
            .putFloat(KEY_AIM_BEST_ACCURACY, newBestAcc)
            .putLong(KEY_AIM_BEST_REACTION, newBestReaction)
            .putInt(KEY_AIM_SESSIONS, current.aimSessionsCompleted + 1)
            .apply()
    }

    data class KeyValidationResult(
        val success: Boolean,
        val message: String
    )

    companion object {
        private const val PREFS_NAME = "rt_pro_panel_prefs"
        private const val KEY_LOGGED_IN = "vip_logged_in"
        private const val KEY_ACTIVE_KEY_MASKED = "vip_active_key_masked"
        private const val KEY_ACTIVE_KEY_HASH = "vip_active_key_hash"
        private const val KEY_LOGIN_TIMESTAMP = "vip_login_timestamp"
        private const val KEY_OVERLAY_ACTIVE = "overlay_service_active"
        private const val KEY_OVERLAY_EXPANDED = "overlay_expanded"
        private const val KEY_MINI_HUD = "mini_hud_enabled"
        private const val KEY_BUBBLE_X = "bubble_x"
        private const val KEY_BUBBLE_Y = "bubble_y"
        private const val KEY_CROSSHAIR_ENABLED = "crosshair_enabled"
        private const val KEY_CROSSHAIR_STYLE = "crosshair_style"
        private const val KEY_CROSSHAIR_SIZE = "crosshair_size"
        private const val KEY_CROSSHAIR_THICKNESS = "crosshair_thickness"
        private const val KEY_CROSSHAIR_GAP = "crosshair_gap"
        private const val KEY_CROSSHAIR_COLOR = "crosshair_color"
        private const val KEY_CROSSHAIR_OPACITY = "crosshair_opacity"
        private const val KEY_FOV_ENABLED = "fov_enabled"
        private const val KEY_FOV_RADIUS = "fov_radius"
        private const val KEY_FOV_STROKE = "fov_stroke"
        private const val KEY_FOV_COLOR = "fov_color"
        private const val KEY_FOV_OPACITY = "fov_opacity"
        private const val KEY_FOV_DASHED = "fov_dashed"
        private const val KEY_AIM_BEST_SCORE = "aim_best_score"
        private const val KEY_AIM_BEST_ACCURACY = "aim_best_accuracy"
        private const val KEY_AIM_BEST_REACTION = "aim_best_reaction"
        private const val KEY_AIM_SESSIONS = "aim_sessions_completed"

        private const val KEY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val KEY_REGEX = Regex("^RT-ZENE-[A-Z0-9]{4}-[A-Z0-9]{4}$")
        private val MASTER_TRIAL_KEYS = setOf(
            "RT-ZENE-2026-VIP1",
            "RT-PRO-2026-RMX1"
        )

        @Volatile
        private var instance: PanelPreferences? = null

        fun getInstance(context: Context): PanelPreferences {
            return instance ?: synchronized(this) {
                instance ?: PanelPreferences(context).also { instance = it }
            }
        }

        fun generateLocalTrialKey(): String {
            val rng = SecureRandom()
            val seg1 = buildString(4) {
                repeat(4) { append(KEY_ALPHABET[rng.nextInt(KEY_ALPHABET.length)]) }
            }
            val checksum = computeSegmentChecksum(seg1)
            val tail = buildString(2) {
                repeat(2) { append(KEY_ALPHABET[rng.nextInt(KEY_ALPHABET.length)]) }
            }
            return "RT-ZENE-$seg1-$checksum$tail"
        }

        fun isValidOfflineKey(key: String): Boolean {
            val normalized = key.trim().uppercase()
            if (normalized in MASTER_TRIAL_KEYS) return true
            if (!KEY_REGEX.matches(normalized)) return false
            val parts = normalized.split("-")
            if (parts.size != 4) return false
            val seg1 = parts[2]
            val seg2 = parts[3]
            return seg2.startsWith(computeSegmentChecksum(seg1))
        }

        private fun computeSegmentChecksum(segment: String): String {
            var sum = 17
            for (ch in segment) {
                sum = (sum * 31 + ch.code) and 0x7FFF
            }
            val c1 = KEY_ALPHABET[sum % KEY_ALPHABET.length]
            val c2 = KEY_ALPHABET[(sum / KEY_ALPHABET.length) % KEY_ALPHABET.length]
            return "$c1$c2"
        }

        private fun maskKey(key: String): String {
            return if (key.length >= 14) {
                key.substring(0, 8) + "****-" + key.takeLast(4)
            } else {
                "RT-****-VIP"
            }
        }
    }
}
