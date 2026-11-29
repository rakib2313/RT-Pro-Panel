package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DeviceTelemetrySnapshot
import com.example.ui.components.CyberGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorderCrimson
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.ToxicLime
import kotlin.math.roundToInt

@Composable
fun TelemetryHudScreen(
    telemetry: DeviceTelemetrySnapshot,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Real Display & App Frame Pacing Card
        CyberGlassCard(
            modifier = Modifier.widthIn(max = 640.dp),
            borderColor = GlassBorderCyan
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = ElectricCyan)
                    Text(
                        text = "DEVICE DISPLAY & FRAME PACING",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                StatusPill(text = "REAL OS API", accentColor = ToxicLime)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TelemetryMetricBlock(
                    label = "DISPLAY REFRESH",
                    value = "${telemetry.displayRefreshHz.roundToInt()} Hz",
                    accent = ElectricCyan
                )
                TelemetryMetricBlock(
                    label = "APP UI FPS",
                    value = if (telemetry.appFrameRateFps > 0) "${telemetry.appFrameRateFps} fps" else "--",
                    accent = ToxicLime
                )
                TelemetryMetricBlock(
                    label = "FRAME TIME",
                    value = if (telemetry.appFrameTimeMs > 0f) {
                        String.format("%.1f ms", telemetry.appFrameTimeMs)
                    } else "--",
                    accent = SolarGold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Supported Panel Modes: ${telemetry.supportedModesHz.joinToString("Hz, ")}Hz",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onRefresh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("refresh_telemetry_button"),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("SAMPLE HARDWARE TELEMETRY", style = MaterialTheme.typography.labelLarge)
            }
        }

        // 2. Real Memory, Battery & Thermal Card
        CyberGlassCard(
            modifier = Modifier.widthIn(max = 640.dp),
            borderColor = GlassBorderCyan
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Memory, contentDescription = null, tint = ElectricCyan)
                Text(
                    text = "SYSTEM MEMORY & THERMALS",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val usedMb = (telemetry.totalRamMb - telemetry.availableRamMb).coerceAtLeast(0L)
            val ramRatio = if (telemetry.totalRamMb > 0) {
                (usedMb.toFloat() / telemetry.totalRamMb.toFloat()).coerceIn(0f, 1f)
            } else 0f

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "System RAM Usage",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )
                Text(
                    text = "${usedMb} MB / ${telemetry.totalRamMb} MB",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { ramRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (telemetry.lowMemory) NeonCrimson else ElectricCyan,
                trackColor = SubtleDivider
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = SubtleDivider)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Filled.BatteryChargingFull,
                        contentDescription = null,
                        tint = ToxicLime,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Battery ${if (telemetry.batteryLevelPct >= 0) "${telemetry.batteryLevelPct}%" else "--"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite
                    )
                }
                Text(
                    text = String.format("%.1f °C  •  %s", telemetry.batteryTempC, telemetry.thermalStatusLabel),
                    style = MaterialTheme.typography.labelMedium,
                    color = SolarGold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Hardware: ${telemetry.manufacturer} ${telemetry.deviceModel}  •  Android ${telemetry.androidRelease}  •  ${telemetry.cpuCores} CPU Cores",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
        }

        // 3. Honest Distinction: Device Metrics vs Game Metrics
        CyberGlassCard(
            modifier = Modifier.widthIn(max = 640.dp),
            borderColor = GlassBorderCrimson
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = NeonCrimson)
                    Text(
                        text = "EXTERNAL GAME METRICS",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                StatusPill(text = "UNAVAILABLE", accentColor = NeonCrimson)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TelemetryMetricBlock(
                    label = "GAME ENGINE FPS",
                    value = "N/A (No SDK)",
                    accent = MutedSlate
                )
                TelemetryMetricBlock(
                    label = "GAME SERVER PING",
                    value = "N/A (No SDK)",
                    accent = MutedSlate
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Android 15 sandboxing prevents third-party apps from reading another game's internal frame buffer or live match server latency without an official game telemetry API. RT Pro Panel only displays genuine DisplayManager & Choreographer device measurements and never invents fake game FPS or ping.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun TelemetryMetricBlock(
    label: String,
    value: String,
    accent: Color
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSlate
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accent
        )
    }
}
