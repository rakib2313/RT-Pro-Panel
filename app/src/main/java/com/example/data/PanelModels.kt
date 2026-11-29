package com.example.data

import android.graphics.Color as AndroidColor

enum class CrosshairStyle(val label: String) {
    CLASSIC_PLUS("Classic +"),
    TACTICAL_DOT("Tactical Dot"),
    CYBER_BRACKET("Cyber Bracket"),
    OPEN_CROSS("Open Cross");

    fun next(): CrosshairStyle {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

data class NeonColorOption(
    val name: String,
    val argb: Int
)

object NeonPalette {
    val options = listOf(
        NeonColorOption("Cyan", AndroidColor.parseColor("#00F0FF")),
        NeonColorOption("Crimson", AndroidColor.parseColor("#FF1E42")),
        NeonColorOption("Lime", AndroidColor.parseColor("#39FF14")),
        NeonColorOption("Gold", AndroidColor.parseColor("#FFD600")),
        NeonColorOption("White", AndroidColor.parseColor("#FFFFFF"))
    )

    fun labelFor(argb: Int): String =
        options.firstOrNull { it.argb == argb }?.name ?: "Custom"
}

data class PanelSettings(
    val isLoggedIn: Boolean = false,
    val activeKeyMasked: String = "",
    val loginTimestamp: Long = 0L,
    val overlayServiceActive: Boolean = false,
    val overlayExpanded: Boolean = false,
    val miniHudEnabled: Boolean = true,
    val bubbleX: Int = 24,
    val bubbleY: Int = 260,
    val crosshairEnabled: Boolean = false,
    val crosshairStyle: CrosshairStyle = CrosshairStyle.OPEN_CROSS,
    val crosshairSizeDp: Float = 28f,
    val crosshairThicknessDp: Float = 2.5f,
    val crosshairGapDp: Float = 6f,
    val crosshairColorArgb: Int = NeonPalette.options[0].argb,
    val crosshairOpacity: Float = 0.95f,
    val fovEnabled: Boolean = false,
    val fovRadiusDp: Float = 92f,
    val fovStrokeDp: Float = 2.0f,
    val fovColorArgb: Int = NeonPalette.options[1].argb,
    val fovOpacity: Float = 0.78f,
    val fovDashed: Boolean = true,
    val aimBestScore: Int = 0,
    val aimBestAccuracy: Float = 0f,
    val aimBestReactionMs: Long = 0L,
    val aimSessionsCompleted: Int = 0
)

enum class AimDifficulty(
    val label: String,
    val targetRadiusDp: Float,
    val durationSeconds: Int
) {
    STANDARD("Standard", 30f, 30),
    PRECISION("Precision", 20f, 30),
    SPEED_FLICK("Speed Flick", 24f, 20)
}

data class DeviceTelemetrySnapshot(
    val displayRefreshHz: Float = 60f,
    val supportedModesHz: List<Int> = listOf(60),
    val appFrameRateFps: Int = 0,
    val appFrameTimeMs: Float = 0f,
    val availableRamMb: Long = 0L,
    val totalRamMb: Long = 0L,
    val lowMemory: Boolean = false,
    val batteryLevelPct: Int = -1,
    val batteryTempC: Float = 0f,
    val thermalStatusLabel: String = "Nominal",
    val deviceModel: String = "",
    val manufacturer: String = "",
    val androidRelease: String = "",
    val cpuCores: Int = 1
)

data class AuthorizedPlayerCoord(
    val callsign: String,
    val team: String,
    val normX: Float,
    val normY: Float,
    val distanceMeters: Float
)

data class AuthorizedTelemetryPacket(
    val matchId: String,
    val providerName: String,
    val timestampMs: Long,
    val isAuthorizedSignature: Boolean,
    val coordinates: List<AuthorizedPlayerCoord>
)
