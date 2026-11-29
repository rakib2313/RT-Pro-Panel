package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.AimDifficulty
import com.example.data.PanelSettings
import com.example.ui.AimLabUiState
import com.example.ui.components.CyberGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorderCrimson
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SolarGold
import com.example.ui.theme.ToxicLime
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AimLabScreen(
    aimState: AimLabUiState,
    settings: PanelSettings,
    onSelectDifficulty: (AimDifficulty) -> Unit,
    onStartDrill: () -> Unit,
    onStopDrill: () -> Unit,
    onTargetHit: () -> Unit,
    onTargetMiss: () -> Unit
) {
    val density = LocalDensity.current
    var arenaSize by remember { mutableStateOf(IntSize.Zero) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header & Drill Controls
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
                    Icon(Icons.Filled.TrackChanges, contentDescription = null, tint = ElectricCyan)
                    Text(
                        text = "AIM REACTION LAB",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                StatusPill(
                    text = if (aimState.isRunning) "${aimState.secondsRemaining}s LIVE" else "READY",
                    accentColor = if (aimState.isRunning) NeonCrimson else ElectricCyan
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AimDifficulty.entries.forEach { diff ->
                    FilterChip(
                        selected = diff == aimState.difficulty,
                        onClick = { onSelectDifficulty(diff) },
                        enabled = !aimState.isRunning,
                        label = { Text("${diff.label} (${diff.durationSeconds}s)") },
                        modifier = Modifier.testTag("aim_diff_${diff.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan,
                            selectedLabelColor = MatteBlack,
                            containerColor = ObsidianElevated,
                            labelColor = PureWhite
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Live Metrics Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AimMetricTile("HITS", "${aimState.hits}", ElectricCyan)
                AimMetricTile(
                    "ACCURACY",
                    "${aimState.accuracyPct.roundToInt()}%",
                    ToxicLime
                )
                AimMetricTile(
                    "AVG REACT",
                    if (aimState.avgReactionMs > 0) "${aimState.avgReactionMs}ms" else "--",
                    SolarGold
                )
                AimMetricTile("STREAK", "${aimState.streak}", NeonCrimson)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartDrill,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("aim_start_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCrimson,
                        contentColor = PureWhite
                    )
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (aimState.isRunning) "RESTART" else "START DRILL",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (aimState.isRunning) {
                    OutlinedButton(
                        onClick = onStopDrill,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("aim_stop_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("RESET", color = ElectricCyan)
                    }
                }
            }
        }

        // Interactive Target Arena
        Box(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .height(310.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF151C2B), Color(0xFF07080D))
                    )
                )
                .border(
                    width = 1.5.dp,
                    color = if (aimState.isRunning) ElectricCyan else GlassBorderCrimson,
                    shape = RoundedCornerShape(18.dp)
                )
                .onSizeChanged { arenaSize = it }
                .pointerInput(aimState.isRunning, aimState.currentTarget) {
                    detectTapGestures { tapOffset ->
                        if (!aimState.isRunning) return@detectTapGestures
                        val target = aimState.currentTarget ?: return@detectTapGestures
                        if (arenaSize.width <= 0 || arenaSize.height <= 0) return@detectTapGestures

                        val targetCenter = Offset(
                            x = target.normX * arenaSize.width,
                            y = target.normY * arenaSize.height
                        )
                        val radiusPx = with(density) { aimState.difficulty.targetRadiusDp.dp.toPx() }
                        val dist = hypot(tapOffset.x - targetCenter.x, tapOffset.y - targetCenter.y)
                        if (dist <= radiusPx * 1.15f) {
                            onTargetHit()
                        } else {
                            onTargetMiss()
                        }
                    }
                }
                .testTag("aim_arena_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 36.dp.toPx()
                var gx = step
                while (gx < size.width) {
                    drawLine(Color(0x1400F0FF), Offset(gx, 0f), Offset(gx, size.height), 1f)
                    gx += step
                }
                var gy = step
                while (gy < size.height) {
                    drawLine(Color(0x1400F0FF), Offset(0f, gy), Offset(size.width, gy), 1f)
                    gy += step
                }

                val target = aimState.currentTarget
                if (aimState.isRunning && target != null) {
                    val center = Offset(target.normX * size.width, target.normY * size.height)
                    val radiusPx = aimState.difficulty.targetRadiusDp.dp.toPx()

                    drawCircle(
                        color = NeonCrimson.copy(alpha = 0.25f),
                        radius = radiusPx * 1.32f,
                        center = center
                    )
                    drawCircle(
                        color = NeonCrimson,
                        radius = radiusPx,
                        center = center
                    )
                    drawCircle(
                        color = ElectricCyan,
                        radius = radiusPx,
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = PureWhite,
                        radius = radiusPx * 0.26f,
                        center = center
                    )
                }
            }

            if (!aimState.isRunning) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (aimState.isFinished) "DRILL COMPLETE" else "TAP START DRILL",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (aimState.isFinished) {
                            "Score ${aimState.score.coerceAtLeast(0)}  •  ${aimState.hits}/${aimState.totalShots} Hits (${aimState.accuracyPct.roundToInt()}%)  •  Avg ${aimState.avgReactionMs}ms"
                        } else {
                            "Tap neon targets quickly while minimizing missed clicks to build reaction speed."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ElectricCyan
                    )
                }
            }
        }

        // Persistent Personal Bests
        CyberGlassCard(
            modifier = Modifier.widthIn(max = 640.dp),
            borderColor = GlassBorderCrimson
        ) {
            Text(
                text = "SAVED PRACTICE RECORDS",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AimMetricTile("BEST SCORE", "${settings.aimBestScore}", ElectricCyan)
                AimMetricTile(
                    "BEST ACC",
                    "${settings.aimBestAccuracy.roundToInt()}%",
                    ToxicLime
                )
                AimMetricTile(
                    "FASTEST AVG",
                    if (settings.aimBestReactionMs > 0) "${settings.aimBestReactionMs}ms" else "--",
                    SolarGold
                )
                AimMetricTile("SESSIONS", "${settings.aimSessionsCompleted}", MutedSlate)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun AimMetricTile(
    label: String,
    value: String,
    valueColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSlate
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor
        )
    }
}
