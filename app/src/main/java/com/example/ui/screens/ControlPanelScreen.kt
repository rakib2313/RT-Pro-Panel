package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CrosshairStyle
import com.example.data.PanelSettings
import com.example.ui.components.ColorSwatchSelector
import com.example.ui.components.CyberGlassCard
import com.example.ui.components.CyberSliderRow
import com.example.ui.components.NeonToggleRow
import com.example.ui.components.ReticlePreviewBox
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorderCrimson
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ToxicLime
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControlPanelScreen(
    settings: PanelSettings,
    canDrawOverlays: Boolean,
    hasNotificationPermission: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onToggleOverlay: (Boolean) -> Unit,
    onToggleMiniHud: (Boolean) -> Unit,
    onToggleCrosshair: (Boolean) -> Unit,
    onSelectCrosshairStyle: (CrosshairStyle) -> Unit,
    onCrosshairSizeChange: (Float) -> Unit,
    onCrosshairThicknessChange: (Float) -> Unit,
    onCrosshairGapChange: (Float) -> Unit,
    onCrosshairColorChange: (Int) -> Unit,
    onCrosshairOpacityChange: (Float) -> Unit,
    onToggleFov: (Boolean) -> Unit,
    onFovRadiusChange: (Float) -> Unit,
    onFovStrokeChange: (Float) -> Unit,
    onFovColorChange: (Int) -> Unit,
    onFovOpacityChange: (Float) -> Unit,
    onToggleFovDashed: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Floating Overlay Service Control Card
        CyberGlassCard(
            modifier = Modifier.widthIn(max = 640.dp),
            borderColor = if (settings.overlayServiceActive) GlassBorderCyan else GlassBorderCrimson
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
                    Icon(Icons.Filled.Layers, contentDescription = null, tint = ElectricCyan)
                    Text(
                        text = "FLOATING OVERLAY ENGINE",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                StatusPill(
                    text = if (settings.overlayServiceActive) "ACTIVE" else "STANDBY",
                    accentColor = if (settings.overlayServiceActive) ToxicLime else NeonCrimson
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!canDrawOverlays) {
                Text(
                    text = "Android 15 requires 'Display over other apps' permission so the floating RT logo, crosshair, and FOV ring stay visible over games.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onRequestOverlayPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("grant_overlay_permission_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCrimson,
                        contentColor = PureWhite
                    )
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("GRANT OVERLAY PERMISSION", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                NeonToggleRow(
                    title = "Floating RT Panel Overlay",
                    subtitle = "Draws floating RT bubble + reticle via TYPE_APPLICATION_OVERLAY",
                    checked = settings.overlayServiceActive,
                    onCheckedChange = onToggleOverlay,
                    accentColor = ToxicLime,
                    testTag = "overlay_master_switch"
                )
                NeonToggleRow(
                    title = "Mini Display Hz Badge",
                    subtitle = "Show live display refresh rate inside the expanded floating panel",
                    checked = settings.miniHudEnabled,
                    onCheckedChange = onToggleMiniHud,
                    accentColor = ElectricCyan,
                    testTag = "mini_hud_switch"
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRequestNotificationPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("grant_notification_permission_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan)
                ) {
                    Icon(
                        Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "ENABLE FOREGROUND NOTIFICATION",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan
                    )
                }
            }
        }

        // 2. Live Reticle & FOV Preview
        CyberGlassCard(
            modifier = Modifier.widthIn(max = 640.dp),
            borderColor = GlassBorderCyan
        ) {
            Text(
                text = "LIVE RETICLE & FOV PREVIEW",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            Spacer(modifier = Modifier.height(10.dp))
            ReticlePreviewBox(settings = settings)
        }

        // 3. Custom Crosshair Controls
        CyberGlassCard(
            modifier = Modifier.widthIn(max = 640.dp),
            borderColor = GlassBorderCyan
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, tint = ElectricCyan)
                Text(
                    text = "CUSTOM CROSSHAIR",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            NeonToggleRow(
                title = "Enable Floating Crosshair",
                subtitle = "Centered tactile reticle rendered over your screen",
                checked = settings.crosshairEnabled,
                onCheckedChange = onToggleCrosshair,
                accentColor = ElectricCyan,
                testTag = "crosshair_enable_switch"
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Reticle Geometry",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CrosshairStyle.entries.forEach { style ->
                    val selected = style == settings.crosshairStyle
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCrosshairStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.testTag("crosshair_style_${style.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan,
                            selectedLabelColor = MatteBlack,
                            containerColor = ObsidianElevated,
                            labelColor = PureWhite
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            CyberSliderRow(
                label = "Crosshair Size",
                valueText = "${settings.crosshairSizeDp.roundToInt()} dp",
                value = settings.crosshairSizeDp,
                valueRange = 12f..64f,
                onValueChange = onCrosshairSizeChange,
                accentColor = ElectricCyan,
                testTag = "crosshair_size_slider"
            )
            CyberSliderRow(
                label = "Line Thickness",
                valueText = String.format("%.1f dp", settings.crosshairThicknessDp),
                value = settings.crosshairThicknessDp,
                valueRange = 1.5f..6f,
                onValueChange = onCrosshairThicknessChange,
                accentColor = ElectricCyan,
                testTag = "crosshair_thickness_slider"
            )
            if (settings.crosshairStyle == CrosshairStyle.OPEN_CROSS) {
                CyberSliderRow(
                    label = "Center Gap",
                    valueText = "${settings.crosshairGapDp.roundToInt()} dp",
                    value = settings.crosshairGapDp,
                    valueRange = 2f..16f,
                    onValueChange = onCrosshairGapChange,
                    accentColor = ElectricCyan,
                    testTag = "crosshair_gap_slider"
                )
            }
            CyberSliderRow(
                label = "Reticle Opacity",
                valueText = "${(settings.crosshairOpacity * 100).roundToInt()}%",
                value = settings.crosshairOpacity,
                valueRange = 0.3f..1.0f,
                onValueChange = onCrosshairOpacityChange,
                accentColor = ElectricCyan,
                testTag = "crosshair_opacity_slider"
            )
            Spacer(modifier = Modifier.height(4.dp))
            ColorSwatchSelector(
                label = "Crosshair Color",
                selectedArgb = settings.crosshairColorArgb,
                onSelect = onCrosshairColorChange,
                testTagPrefix = "crosshair_color"
            )
        }

        // 4. FOV Circle Controls
        CyberGlassCard(
            modifier = Modifier.widthIn(max = 640.dp),
            borderColor = GlassBorderCrimson
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.RadioButtonChecked, contentDescription = null, tint = NeonCrimson)
                Text(
                    text = "FOV VISUAL CIRCLE",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            NeonToggleRow(
                title = "Enable FOV Circle",
                subtitle = "Smooth center-screen visual reference ring",
                checked = settings.fovEnabled,
                onCheckedChange = onToggleFov,
                accentColor = NeonCrimson,
                testTag = "fov_enable_switch"
            )
            NeonToggleRow(
                title = "Tactical Segmented Ring",
                subtitle = "Switch between dashed tactical arc and solid perimeter",
                checked = settings.fovDashed,
                onCheckedChange = onToggleFovDashed,
                accentColor = NeonCrimson,
                testTag = "fov_dashed_switch"
            )
            Spacer(modifier = Modifier.height(6.dp))
            CyberSliderRow(
                label = "FOV Radius",
                valueText = "${settings.fovRadiusDp.roundToInt()} dp",
                value = settings.fovRadiusDp,
                valueRange = 40f..180f,
                onValueChange = onFovRadiusChange,
                accentColor = NeonCrimson,
                testTag = "fov_radius_slider"
            )
            CyberSliderRow(
                label = "Ring Stroke",
                valueText = String.format("%.1f dp", settings.fovStrokeDp),
                value = settings.fovStrokeDp,
                valueRange = 1.0f..5.0f,
                onValueChange = onFovStrokeChange,
                accentColor = NeonCrimson,
                testTag = "fov_stroke_slider"
            )
            CyberSliderRow(
                label = "Ring Opacity",
                valueText = "${(settings.fovOpacity * 100).roundToInt()}%",
                value = settings.fovOpacity,
                valueRange = 0.2f..1.0f,
                onValueChange = onFovOpacityChange,
                accentColor = NeonCrimson,
                testTag = "fov_opacity_slider"
            )
            Spacer(modifier = Modifier.height(4.dp))
            ColorSwatchSelector(
                label = "FOV Ring Color",
                selectedArgb = settings.fovColorArgb,
                onSelect = onFovColorChange,
                testTagPrefix = "fov_color"
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
