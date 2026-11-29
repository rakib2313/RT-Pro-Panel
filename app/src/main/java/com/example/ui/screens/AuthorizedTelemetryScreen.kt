package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.AuthorizedTelemetryUiState
import com.example.ui.components.CyberGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorderCrimson
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.ToxicLime

@Composable
fun AuthorizedTelemetryScreen(
    uiState: AuthorizedTelemetryUiState,
    onEndpointChanged: (String) -> Unit,
    onPayloadChanged: (String) -> Unit,
    onLoadSampleSchema: () -> Unit,
    onValidateAndRender: () -> Unit,
    onClearTelemetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Authorized Coordinate Viewport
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
                    Icon(Icons.Filled.Radar, contentDescription = null, tint = ElectricCyan)
                    Text(
                        text = "AUTHORIZED TELEMETRY VIEW",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                StatusPill(
                    text = if (uiState.activePacket != null) "AUTHORIZED FEED" else "NO FEED",
                    accentColor = if (uiState.activePacket != null) ToxicLime else MutedSlate
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF131B29), Color(0xFF07080D))
                        )
                    )
                    .border(1.dp, GlassBorderCyan, RoundedCornerShape(14.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = minOf(cx, cy) * 0.85f

                    listOf(0.35f, 0.68f, 1.0f).forEach { factor ->
                        drawCircle(
                            color = Color(0x2800F0FF),
                            radius = maxR * factor,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                    drawLine(Color(0x2800F0FF), Offset(cx, 0f), Offset(cx, size.height), 1f)
                    drawLine(Color(0x2800F0FF), Offset(0f, cy), Offset(size.width, cy), 1f)

                    val packet = uiState.activePacket
                    if (packet != null && packet.isAuthorizedSignature) {
                        packet.coordinates.forEach { coord ->
                            val px = coord.normX * size.width
                            val py = coord.normY * size.height
                            drawCircle(
                                color = ElectricCyan.copy(alpha = 0.25f),
                                radius = 14.dp.toPx(),
                                center = Offset(px, py)
                            )
                            drawCircle(
                                color = NeonCrimson,
                                radius = 6.dp.toPx(),
                                center = Offset(px, py)
                            )
                            drawCircle(
                                color = PureWhite,
                                radius = 2.dp.toPx(),
                                center = Offset(px, py)
                            )
                        }
                    }
                }

                if (uiState.activePacket == null) {
                    Text(
                        text = "AWAITING AUTHORIZED API TELEMETRY\n(Zero Fabricated Coordinates)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSlate,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = uiState.statusNote,
                style = MaterialTheme.typography.bodySmall,
                color = if (uiState.isError) NeonCrimson else ElectricCyan
            )

            uiState.activePacket?.let { packet ->
                Spacer(modifier = Modifier.height(8.dp))
                packet.coordinates.forEach { coord ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${coord.callsign} (${coord.team})",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite
                        )
                        Text(
                            text = String.format(
                                "X=%.2f Y=%.2f • %.1fm",
                                coord.normX,
                                coord.normY,
                                coord.distanceMeters
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
            }
        }

        // 2. Authorized Telemetry Input & Validator
        CyberGlassCard(
            modifier = Modifier.widthIn(max = 640.dp),
            borderColor = GlassBorderCyan
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Api, contentDescription = null, tint = ElectricCyan)
                Text(
                    text = "OBSERVER / SDK TELEMETRY CONNECTOR",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Supply a signed tournament spectator or authorized SDK JSON telemetry payload to inspect verified coordinates.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = uiState.endpointUrl,
                onValueChange = onEndpointChanged,
                label = { Text("Authorized Telemetry Endpoint (Optional)") },
                placeholder = { Text("https://api.example-league.org/v1/observer") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = SubtleDivider,
                    focusedLabelColor = ElectricCyan,
                    unfocusedLabelColor = MutedSlate,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("telemetry_endpoint_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = uiState.payloadInput,
                onValueChange = onPayloadChanged,
                label = { Text("Authorized Telemetry JSON Payload") },
                minLines = 4,
                maxLines = 8,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = SubtleDivider,
                    focusedLabelColor = ElectricCyan,
                    unfocusedLabelColor = MutedSlate,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("telemetry_payload_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onLoadSampleSchema,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("load_sample_schema_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan)
                ) {
                    Text("LOAD SCHEMA", color = ElectricCyan, style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = onValidateAndRender,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("validate_telemetry_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = MatteBlack
                    )
                ) {
                    Text("VALIDATE FEED", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (uiState.activePacket != null || uiState.payloadInput.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onClearTelemetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("clear_telemetry_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonCrimson)
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = NeonCrimson, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CLEAR FEED", color = NeonCrimson)
                }
            }
        }

        // 3. Integrity & Fair-Play Compliance Notice
        CyberGlassCard(
            modifier = Modifier.widthIn(max = 640.dp),
            borderColor = GlassBorderCrimson
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NeonCrimson)
                Text(
                    text = "AUTHORIZED INTEGRITY POLICY",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "RT Pro Panel does not inspect protected game memory, inject code, bypass anti-cheat, or generate unauthorized ESP/auto-aim overlays. Coordinates are rendered strictly from verified, user-supplied authorized observer telemetry payloads.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
