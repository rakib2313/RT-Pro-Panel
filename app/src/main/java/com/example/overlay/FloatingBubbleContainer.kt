package com.example.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import com.example.R
import com.example.data.NeonPalette
import com.example.data.PanelPreferences
import com.example.data.PanelSettings
import kotlin.math.abs
import kotlin.math.roundToInt

@SuppressLint("ViewConstructor")
class FloatingBubbleContainer(
    context: Context,
    private val prefs: PanelPreferences,
    private val onDragDelta: (dx: Int, dy: Int) -> Unit,
    private val onDragFinished: () -> Unit,
    private val onToggleExpand: (expanded: Boolean) -> Unit,
    private val onOpenMainApp: () -> Unit,
    private val onStopOverlay: () -> Unit
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val bubbleRoot: FrameLayout
    private val expandedRoot: LinearLayout
    private val hudPillText: TextView

    private val crosshairSwitch: Switch
    private val crosshairStyleButton: TextView
    private val crosshairSizeLabel: TextView
    private val crosshairSwatchViews = mutableListOf<Pair<Int, View>>()

    private val fovSwitch: Switch
    private val fovRadiusLabel: TextView
    private val fovSwatchViews = mutableListOf<Pair<Int, View>>()

    private var suppressCallbacks = false

    private val colorCrimson = Color.parseColor("#FF1E42")
    private val colorCyan = Color.parseColor("#00F0FF")
    private val colorObsidian = Color.parseColor("#EC0D1018")
    private val colorCard = Color.parseColor("#D9151B28")
    private val colorText = Color.parseColor("#F4F7FB")
    private val colorMuted = Color.parseColor("#9BA6BC")

    init {
        bubbleRoot = createFloatingBubble()
        addView(bubbleRoot)

        hudPillText = TextView(context).apply {
            setTextColor(colorCyan)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            text = "DISPLAY: -- Hz"
        }

        crosshairSwitch = createNeonSwitch()
        crosshairStyleButton = createActionChip("Style: Open Cross")
        crosshairSizeLabel = createValueLabel("28 dp")

        fovSwitch = createNeonSwitch()
        fovRadiusLabel = createValueLabel("92 dp")

        expandedRoot = createExpandedPanel()
        addView(expandedRoot)

        bindEvents()
        applySettings(prefs.current())
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createFloatingBubble(): FrameLayout {
        val sizePx = dp(56)
        val container = FrameLayout(context).apply {
            layoutParams = LayoutParams(sizePx, sizePx)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#F00B0D14"))
                setStroke(dp(2), colorCrimson)
            }
            elevation = dp(10).toFloat()
            contentDescription = "RT Pro Panel Floating Logo"
        }

        val icon = ImageView(context).apply {
            val pad = dp(6)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT).apply {
                setMargins(pad, pad, pad, pad)
            }
            setImageResource(R.drawable.img_rt_icon_core)
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            outlineProvider = object : android.view.ViewOutlineProvider() {
                override fun getOutline(view: View, outline: android.graphics.Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }
        }
        container.addView(icon)

        val badge = TextView(context).apply {
            text = "RT"
            setTextColor(colorCyan)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(6).toFloat()
                setColor(Color.parseColor("#E608090D"))
                setStroke(dp(1), colorCyan)
            }
            setPadding(dp(4), dp(1), dp(4), dp(1))
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM or Gravity.END
            }
        }
        container.addView(badge)

        var downRawX = 0f
        var downRawY = 0f
        var lastRawX = 0f
        var lastRawY = 0f
        var isDragging = false

        container.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    isDragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val totalDx = event.rawX - downRawX
                    val totalDy = event.rawY - downRawY
                    if (!isDragging && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val stepDx = (event.rawX - lastRawX).roundToInt()
                        val stepDy = (event.rawY - lastRawY).roundToInt()
                        lastRawX = event.rawX
                        lastRawY = event.rawY
                        onDragDelta(stepDx, stepDy)
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isDragging) {
                        onDragFinished()
                    } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                        onToggleExpand(true)
                    }
                    true
                }

                else -> false
            }
        }
        return container
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createExpandedPanel(): LinearLayout {
        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels
        val panelWidth = minOf(dp(292), (screenWidth * 0.86f).roundToInt())
        val maxBodyHeight = (screenHeight * 0.56f).roundToInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(panelWidth, LayoutParams.WRAP_CONTENT)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18).toFloat()
                setColor(colorObsidian)
                setStroke(dp(1.5f), colorCrimson)
            }
            elevation = dp(14).toFloat()
            setPadding(dp(12), dp(12), dp(12), dp(12))
            visibility = View.GONE
        }

        // Draggable Header Bar
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(2), dp(4), dp(8))
        }

        val titleCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }
        val titleText = TextView(context).apply {
            text = "RT PRO PANEL"
            setTextColor(colorText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
        }
        titleCol.addView(titleText)
        titleCol.addView(hudPillText)

        val collapseBtn = createHeaderIconButton("—", colorCyan) {
            onToggleExpand(false)
        }
        val closeBtn = createHeaderIconButton("✕", colorCrimson) {
            onStopOverlay()
        }

        header.addView(titleCol)
        header.addView(collapseBtn)
        header.addView(spaceWidth(6))
        header.addView(closeBtn)

        var lastRawX = 0f
        var lastRawY = 0f
        header.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - lastRawX).roundToInt()
                    val dy = (event.rawY - lastRawY).roundToInt()
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    onDragDelta(dx, dy)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    onDragFinished()
                    true
                }
                else -> false
            }
        }
        root.addView(header)

        // Scrollable controls container
        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
            )
            isVerticalScrollBarEnabled = true
        }
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        // Crosshair Section Card
        val crosshairCard = createSectionCard("CUSTOM CROSSHAIR", colorCyan).apply {
            addView(createToggleRow("Enable Crosshair", crosshairSwitch))
            addView(spaceHeight(6))
            addView(crosshairStyleButton)
            addView(spaceHeight(6))
            addView(createStepperRow("Size", crosshairSizeLabel,
                onMinus = {
                    val cur = prefs.current().crosshairSizeDp
                    prefs.setCrosshairSizeDp(cur - 4f)
                },
                onPlus = {
                    val cur = prefs.current().crosshairSizeDp
                    prefs.setCrosshairSizeDp(cur + 4f)
                }
            ))
            addView(spaceHeight(6))
            addView(createSwatchRow(crosshairSwatchViews) { colorArg ->
                prefs.setCrosshairColor(colorArg)
            })
        }
        content.addView(crosshairCard)
        content.addView(spaceHeight(8))

        // FOV Circle Section Card
        val fovCard = createSectionCard("FOV CIRCLE", colorCrimson).apply {
            addView(createToggleRow("Enable FOV Ring", fovSwitch))
            addView(spaceHeight(6))
            addView(createStepperRow("Radius", fovRadiusLabel,
                onMinus = {
                    val cur = prefs.current().fovRadiusDp
                    prefs.setFovRadiusDp(cur - 10f)
                },
                onPlus = {
                    val cur = prefs.current().fovRadiusDp
                    prefs.setFovRadiusDp(cur + 10f)
                }
            ))
            addView(spaceHeight(6))
            addView(createSwatchRow(fovSwatchViews) { colorArg ->
                prefs.setFovColor(colorArg)
            })
        }
        content.addView(fovCard)
        content.addView(spaceHeight(10))

        // Open Full App CTA
        val openAppBtn = TextView(context).apply {
            text = "OPEN FULL DASHBOARD"
            setTextColor(Color.parseColor("#08090D"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(colorCyan)
            }
            setOnClickListener { onOpenMainApp() }
        }
        content.addView(openAppBtn)

        scroll.addView(content)
        // Constrain ScrollView height safely for compact phones
        scroll.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            if (v.height > maxBodyHeight) {
                v.layoutParams = LinearLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT,
                    maxBodyHeight
                )
            }
        }
        root.addView(scroll)
        return root
    }

    private fun bindEvents() {
        crosshairSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (!suppressCallbacks) prefs.setCrosshairEnabled(isChecked)
        }
        crosshairStyleButton.setOnClickListener {
            val next = prefs.current().crosshairStyle.next()
            prefs.setCrosshairStyle(next)
        }
        fovSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (!suppressCallbacks) prefs.setFovEnabled(isChecked)
        }
    }

    fun applySettings(settings: PanelSettings) {
        suppressCallbacks = true
        bubbleRoot.visibility = if (settings.overlayExpanded) View.GONE else View.VISIBLE
        expandedRoot.visibility = if (settings.overlayExpanded) View.VISIBLE else View.GONE

        crosshairSwitch.isChecked = settings.crosshairEnabled
        crosshairStyleButton.text = "Reticle: ${settings.crosshairStyle.label}  ▸"
        crosshairSizeLabel.text = "${settings.crosshairSizeDp.roundToInt()} dp"
        updateSwatches(crosshairSwatchViews, settings.crosshairColorArgb)

        fovSwitch.isChecked = settings.fovEnabled
        fovRadiusLabel.text = "${settings.fovRadiusDp.roundToInt()} dp"
        updateSwatches(fovSwatchViews, settings.fovColorArgb)

        hudPillText.visibility = if (settings.miniHudEnabled) View.VISIBLE else View.GONE
        suppressCallbacks = false
    }

    fun updateHudMetrics(refreshHz: Int, appFps: Int) {
        hudPillText.text = if (appFps > 0) {
            "PANEL: ${refreshHz}Hz • UI ${appFps}fps"
        } else {
            "DISPLAY: ${refreshHz}Hz READY"
        }
    }

    private fun updateSwatches(list: List<Pair<Int, View>>, selectedColor: Int) {
        for ((argb, view) in list) {
            val isSelected = argb == selectedColor
            view.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(argb)
                if (isSelected) {
                    setStroke(dp(2.5f), Color.WHITE)
                } else {
                    setStroke(dp(1), Color.parseColor("#55FFFFFF"))
                }
            }
        }
    }

    private fun createSectionCard(title: String, accentColor: Int): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12).toFloat()
                setColor(colorCard)
                setStroke(dp(1), Color.argb(120, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)))
            }
            val label = TextView(context).apply {
                text = title
                setTextColor(accentColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                typeface = Typeface.DEFAULT_BOLD
                letterSpacing = 0.08f
            }
            addView(label)
            addView(spaceHeight(4))
        }
    }

    private fun createToggleRow(label: String, toggle: Switch): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val tv = TextView(context).apply {
                text = label
                setTextColor(colorText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            }
            addView(tv)
            addView(toggle)
        }
    }

    private fun createStepperRow(
        label: String,
        valueText: TextView,
        onMinus: () -> Unit,
        onPlus: () -> Unit
    ): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val title = TextView(context).apply {
                text = label
                setTextColor(colorMuted)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            }
            val minusBtn = createStepButton("-") { onMinus() }
            val plusBtn = createStepButton("+") { onPlus() }
            valueText.setPadding(dp(8), 0, dp(8), 0)
            addView(title)
            addView(minusBtn)
            addView(valueText)
            addView(plusBtn)
        }
    }

    private fun createSwatchRow(
        targetList: MutableList<Pair<Int, View>>,
        onSelect: (Int) -> Unit
    ): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            for (opt in NeonPalette.options) {
                val swatch = View(context).apply {
                    val sz = dp(24)
                    layoutParams = LinearLayout.LayoutParams(sz, sz).apply {
                        setMargins(0, 0, dp(8), 0)
                    }
                    setOnClickListener { onSelect(opt.argb) }
                }
                targetList.add(opt.argb to swatch)
                addView(swatch)
            }
        }
    }

    private fun createActionChip(initialText: String): TextView {
        return TextView(context).apply {
            text = initialText
            setTextColor(colorCyan)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), dp(7), dp(10), dp(7))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor("#2200F0FF"))
                setStroke(dp(1), Color.parseColor("#8800F0FF"))
            }
        }
    }

    private fun createValueLabel(initial: String): TextView {
        return TextView(context).apply {
            text = initial
            setTextColor(colorText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.MONOSPACE
        }
    }

    private fun createStepButton(symbol: String, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = symbol
            setTextColor(colorText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            val size = dp(30)
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor("#242C3D"))
                setStroke(dp(1), Color.parseColor("#55FFFFFF"))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun createHeaderIconButton(symbol: String, borderColor: Int, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = symbol
            setTextColor(borderColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            val size = dp(32)
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#1E2434"))
                setStroke(dp(1), borderColor)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun createNeonSwitch(): Switch {
        return Switch(context).apply {
            val states = arrayOf(
                intArrayOf(android.R.attr.state_checked),
                intArrayOf(-android.R.attr.state_checked)
            )
            thumbTintList = ColorStateList(
                states,
                intArrayOf(colorCyan, Color.parseColor("#8C97AD"))
            )
            trackTintList = ColorStateList(
                states,
                intArrayOf(Color.parseColor("#6600F0FF"), Color.parseColor("#44252D40"))
            )
        }
    }

    private fun spaceHeight(dpVal: Int): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(dpVal))
    }

    private fun spaceWidth(dpVal: Int): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(dp(dpVal), LayoutParams.MATCH_PARENT)
    }

    private fun dp(value: Int): Int = (value * density).roundToInt()
    private fun dp(value: Float): Int = (value * density).roundToInt()
}
