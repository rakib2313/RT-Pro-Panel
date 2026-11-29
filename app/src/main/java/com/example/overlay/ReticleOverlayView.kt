package com.example.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.view.View
import com.example.data.CrosshairStyle
import com.example.data.PanelSettings
import kotlin.math.roundToInt

class ReticleOverlayView(context: Context) : View(context) {

    private var currentSettings: PanelSettings = PanelSettings()
    private val density = resources.displayMetrics.density

    private val crosshairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val crosshairShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.argb(145, 0, 0, 0)
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val fovPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val fovGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    fun updateSettings(settings: PanelSettings) {
        currentSettings = settings
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        if (cx <= 0f || cy <= 0f) return

        val s = currentSettings

        if (s.fovEnabled) {
            drawFovCircle(canvas, cx, cy, s)
        }
        if (s.crosshairEnabled) {
            drawCrosshair(canvas, cx, cy, s)
        }
    }

    private fun drawFovCircle(canvas: Canvas, cx: Float, cy: Float, s: PanelSettings) {
        val radiusPx = s.fovRadiusDp * density
        val strokePx = s.fovStrokeDp * density
        val baseAlpha = (s.fovOpacity * 255).roundToInt().coerceIn(25, 255)
        val rgb = s.fovColorArgb and 0x00FFFFFF

        fovGlowPaint.color = (rgb or ((baseAlpha / 4) shl 24))
        fovGlowPaint.strokeWidth = strokePx * 2.6f
        fovGlowPaint.pathEffect = null
        canvas.drawCircle(cx, cy, radiusPx, fovGlowPaint)

        fovPaint.color = (rgb or (baseAlpha shl 24))
        fovPaint.strokeWidth = strokePx
        fovPaint.pathEffect = if (s.fovDashed) {
            val dash = 14f * density
            val gap = 8f * density
            DashPathEffect(floatArrayOf(dash, gap), 0f)
        } else {
            null
        }
        canvas.drawCircle(cx, cy, radiusPx, fovPaint)
    }

    private fun drawCrosshair(canvas: Canvas, cx: Float, cy: Float, s: PanelSettings) {
        val sizePx = s.crosshairSizeDp * density
        val thickPx = s.crosshairThicknessDp * density
        val gapPx = s.crosshairGapDp * density
        val alpha = (s.crosshairOpacity * 255).roundToInt().coerceIn(40, 255)
        val rgb = s.crosshairColorArgb and 0x00FFFFFF
        val finalColor = rgb or (alpha shl 24)

        crosshairPaint.color = finalColor
        crosshairPaint.strokeWidth = thickPx
        crosshairShadowPaint.strokeWidth = thickPx + (1.6f * density)
        dotPaint.color = finalColor

        when (s.crosshairStyle) {
            CrosshairStyle.CLASSIC_PLUS -> {
                val half = sizePx / 2f
                drawShadowedLine(canvas, cx - half, cy, cx + half, cy)
                drawShadowedLine(canvas, cx, cy - half, cx, cy + half)
            }

            CrosshairStyle.TACTICAL_DOT -> {
                val dotRadius = (thickPx * 1.15f).coerceAtLeast(3f * density)
                dotPaint.color = Color.argb((alpha * 0.6f).roundToInt(), 0, 0, 0)
                canvas.drawCircle(cx, cy, dotRadius + (1.5f * density), dotPaint)
                dotPaint.color = finalColor
                canvas.drawCircle(cx, cy, dotRadius, dotPaint)

                val ringRadius = (sizePx * 0.42f).coerceAtLeast(dotRadius + 4f * density)
                crosshairPaint.strokeWidth = (thickPx * 0.7f).coerceAtLeast(1.2f * density)
                canvas.drawCircle(cx, cy, ringRadius, crosshairPaint)
            }

            CrosshairStyle.OPEN_CROSS -> {
                val outer = (sizePx / 2f).coerceAtLeast(gapPx + 4f * density)
                drawShadowedLine(canvas, cx - outer, cy, cx - gapPx, cy)
                drawShadowedLine(canvas, cx + gapPx, cy, cx + outer, cy)
                drawShadowedLine(canvas, cx, cy - outer, cx, cy - gapPx)
                drawShadowedLine(canvas, cx, cy + gapPx, cx, cy + outer)
                canvas.drawCircle(cx, cy, (thickPx * 0.65f).coerceAtLeast(1.5f * density), dotPaint)
            }

            CrosshairStyle.CYBER_BRACKET -> {
                val half = (sizePx / 2f).coerceAtLeast(8f * density)
                val arm = (half * 0.45f).coerceAtLeast(4f * density)
                // Top-left bracket
                drawShadowedLine(canvas, cx - half, cy - half, cx - half + arm, cy - half)
                drawShadowedLine(canvas, cx - half, cy - half, cx - half, cy - half + arm)
                // Top-right bracket
                drawShadowedLine(canvas, cx + half, cy - half, cx + half - arm, cy - half)
                drawShadowedLine(canvas, cx + half, cy - half, cx + half, cy - half + arm)
                // Bottom-left bracket
                drawShadowedLine(canvas, cx - half, cy + half, cx - half + arm, cy + half)
                drawShadowedLine(canvas, cx - half, cy + half, cx - half, cy + half - arm)
                // Bottom-right bracket
                drawShadowedLine(canvas, cx + half, cy + half, cx + half - arm, cy + half)
                drawShadowedLine(canvas, cx + half, cy + half, cx + half, cy + half - arm)
                // Center precision dot
                canvas.drawCircle(cx, cy, (thickPx * 0.75f).coerceAtLeast(1.8f * density), dotPaint)
            }
        }
    }

    private fun drawShadowedLine(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float
    ) {
        canvas.drawLine(startX, startY, endX, endY, crosshairShadowPaint)
        canvas.drawLine(startX, startY, endX, endY, crosshairPaint)
    }
}
