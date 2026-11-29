package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CrosshairStyle
import com.example.data.NeonPalette
import com.example.data.PanelSettings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorderCrimson
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleDivider
import kotlin.math.roundToInt

@Composable
fun CyberGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = GlassBorderCrimson,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ObsidianCard,
                        Color(0xD90C0F18)
                    )
                )
            )
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun StatusPill(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun NeonToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accentColor: Color = ElectricCyan,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = PureWhite
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MatteBlack,
                checkedTrackColor = accentColor,
                uncheckedThumbColor = MutedSlate,
                uncheckedTrackColor = ObsidianElevated,
                uncheckedBorderColor = SubtleDivider
            )
        )
    }
}

@Composable
fun CyberSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color = ElectricCyan,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = SubtleDivider
            )
        )
    }
}

@Composable
fun ColorSwatchSelector(
    label: String,
    selectedArgb: Int,
    onSelect: (Int) -> Unit,
    testTagPrefix: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$label: ${NeonPalette.labelFor(selectedArgb)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeonPalette.options.forEach { option ->
                val isSelected = option.argb == selectedArgb
                val border by animateColorAsState(
                    targetValue = if (isSelected) PureWhite else Color.Transparent,
                    label = "swatch_border"
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelect(option.argb) }
                        .testTag("${testTagPrefix}_${option.name.lowercase()}")
                        .semantics { contentDescription = "$label color ${option.name}" },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(option.argb))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) border else SubtleDivider,
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun ReticlePreviewBox(
    settings: PanelSettings,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF171E2E), Color(0xFF07080C))
                )
            )
            .border(1.dp, GlassBorderCyan, RoundedCornerShape(14.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            // Subtle tactical reference grid
            val step = 28.dp.toPx()
            var x = cx % step
            while (x < w) {
                drawLine(Color(0x1800F0FF), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = cy % step
            while (y < h) {
                drawLine(Color(0x1800F0FF), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }

            if (settings.fovEnabled) {
                val radius = (settings.fovRadiusDp.dp.toPx()).coerceAtMost(h * 0.45f)
                val stroke = settings.fovStrokeDp.dp.toPx()
                val fovColor = Color(settings.fovColorArgb).copy(alpha = settings.fovOpacity)
                drawCircle(
                    color = fovColor.copy(alpha = settings.fovOpacity * 0.25f),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = stroke * 2.4f)
                )
                drawCircle(
                    color = fovColor,
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(
                        width = stroke,
                        pathEffect = if (settings.fovDashed) {
                            PathEffect.dashPathEffect(floatArrayOf(14.dp.toPx(), 8.dp.toPx()), 0f)
                        } else null
                    )
                )
            }

            if (settings.crosshairEnabled) {
                val color = Color(settings.crosshairColorArgb).copy(alpha = settings.crosshairOpacity)
                val sizePx = settings.crosshairSizeDp.dp.toPx()
                val thickPx = settings.crosshairThicknessDp.dp.toPx()
                val gapPx = settings.crosshairGapDp.dp.toPx()

                when (settings.crosshairStyle) {
                    CrosshairStyle.CLASSIC_PLUS -> {
                        val half = sizePx / 2f
                        drawLine(color, Offset(cx - half, cy), Offset(cx + half, cy), thickPx, StrokeCap.Round)
                        drawLine(color, Offset(cx, cy - half), Offset(cx, cy + half), thickPx, StrokeCap.Round)
                    }
                    CrosshairStyle.TACTICAL_DOT -> {
                        val dotR = (thickPx * 1.15f).coerceAtLeast(3.dp.toPx())
                        drawCircle(color, radius = dotR, center = Offset(cx, cy))
                        drawCircle(
                            color = color,
                            radius = (sizePx * 0.42f).coerceAtLeast(dotR + 4.dp.toPx()),
                            center = Offset(cx, cy),
                            style = Stroke(width = (thickPx * 0.7f).coerceAtLeast(1.2.dp.toPx()))
                        )
                    }
                    CrosshairStyle.OPEN_CROSS -> {
                        val outer = (sizePx / 2f).coerceAtLeast(gapPx + 4.dp.toPx())
                        drawLine(color, Offset(cx - outer, cy), Offset(cx - gapPx, cy), thickPx, StrokeCap.Round)
                        drawLine(color, Offset(cx + gapPx, cy), Offset(cx + outer, cy), thickPx, StrokeCap.Round)
                        drawLine(color, Offset(cx, cy - outer), Offset(cx, cy - gapPx), thickPx, StrokeCap.Round)
                        drawLine(color, Offset(cx, cy + gapPx), Offset(cx, cy + outer), thickPx, StrokeCap.Round)
                        drawCircle(color, radius = (thickPx * 0.65f).coerceAtLeast(1.5.dp.toPx()), center = Offset(cx, cy))
                    }
                    CrosshairStyle.CYBER_BRACKET -> {
                        val half = (sizePx / 2f).coerceAtLeast(8.dp.toPx())
                        val arm = (half * 0.45f).coerceAtLeast(4.dp.toPx())
                        drawLine(color, Offset(cx - half, cy - half), Offset(cx - half + arm, cy - half), thickPx, StrokeCap.Round)
                        drawLine(color, Offset(cx - half, cy - half), Offset(cx - half, cy - half + arm), thickPx, StrokeCap.Round)
                        drawLine(color, Offset(cx + half, cy - half), Offset(cx + half - arm, cy - half), thickPx, StrokeCap.Round)
                        drawLine(color, Offset(cx + half, cy - half), Offset(cx + half, cy - half + arm), thickPx, StrokeCap.Round)
                        drawLine(color, Offset(cx - half, cy + half), Offset(cx - half + arm, cy + half), thickPx, StrokeCap.Round)
                        drawLine(color, Offset(cx - half, cy + half), Offset(cx - half, cy + half - arm), thickPx, StrokeCap.Round)
                        drawLine(color, Offset(cx + half, cy + half), Offset(cx + half - arm, cy + half), thickPx, StrokeCap.Round)
                        drawLine(color, Offset(cx + half, cy + half), Offset(cx + half, cy + half - arm), thickPx, StrokeCap.Round)
                        drawCircle(color, radius = (thickPx * 0.75f).coerceAtLeast(1.8.dp.toPx()), center = Offset(cx, cy))
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                text = if (settings.crosshairEnabled) "RETICLE ON" else "RETICLE OFF",
                accentColor = if (settings.crosshairEnabled) ElectricCyan else MutedSlate
            )
            StatusPill(
                text = if (settings.fovEnabled) "FOV ${settings.fovRadiusDp.roundToInt()}dp" else "FOV OFF",
                accentColor = if (settings.fovEnabled) NeonCrimson else MutedSlate
            )
        }
    }
}
