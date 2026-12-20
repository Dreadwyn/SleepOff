package com.example.sleepoff

import android.Manifest
import android.animation.ArgbEvaluator
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private val easeOut = PathInterpolator(0.22f, 1f, 0.36f, 1f)

    private lateinit var prefs: SharedPreferences
    private var theme: AppTheme = AppTheme.MOON_SLATE
    private var lang: String = Strings.LANG_RU
    private var targetApp: AppTarget = AppTarget.ALL
    private var mode = SleepScheduler.MODE_TIMER
    private var timerMins = 30
    private var autoMins = 10
    private var sens = 1 // 0 strict, 1 balanced, 2 relaxed

    private lateinit var scroll: ScrollView
    private lateinit var titleTv: TextView
    private lateinit var subTv: TextView
    private lateinit var liveDot: View
    private lateinit var liveDotBg: GradientDrawable
    private var livePulse: ObjectAnimator? = null

    private lateinit var themeBtn: FrameLayout
    private lateinit var themeBtnBg: GradientDrawable
    private lateinit var themeIcon: ThemeIconView
    private lateinit var langBtn: TextView
    private lateinit var langBtnBg: GradientDrawable

    private lateinit var accChip: LinearLayout
    private lateinit var accChipBg: GradientDrawable
    private lateinit var accDot: View
    private lateinit var accDotBg: GradientDrawable
    private lateinit var accChipText: TextView

    private lateinit var adminChip: LinearLayout
    private lateinit var adminChipBg: GradientDrawable
    private lateinit var adminDot: View
    private lateinit var adminDotBg: GradientDrawable
    private lateinit var adminChipText: TextView

    private lateinit var targetCapTv: TextView
    private val targetChips = mutableMapOf<AppTarget, TargetChip>()

    private lateinit var dialCard: LinearLayout
    private lateinit var dialCardBg: GradientDrawable
    private lateinit var tabs: FrameLayout
    private lateinit var tabsBg: GradientDrawable
    private lateinit var tabRow: LinearLayout
    private lateinit var tabIndicator: View
    private lateinit var tabIndicatorBg: GradientDrawable
    private lateinit var tab1: TextView
    private lateinit var tab2: TextView

    private lateinit var minus5Btn: TextView
    private lateinit var minus5Bg: GradientDrawable
    private lateinit var plus5Btn: TextView
    private lateinit var plus5Bg: GradientDrawable
    private lateinit var ringFrame: FrameLayout
    private lateinit var ring: RingView
    private lateinit var bigText: TextView
    private lateinit var unitText: TextView
    private lateinit var subDialText: TextView
    private var ringTarget = -1f
    private var numberAnim: ValueAnimator? = null
    private var bigSp = 48f

    private lateinit var chipsRow: LinearLayout
    private val chips = mutableListOf<DurationChip>()
    private lateinit var sensRow: LinearLayout
    private lateinit var sensLabel: TextView
    private val sensBtns = mutableListOf<Pair<TextView, GradientDrawable>>()

    private lateinit var startBtn: FrameLayout
    private lateinit var startBg: GradientDrawable
    private lateinit var startText: TextView
    private lateinit var lockNowBtn: TextView
    private lateinit var lockNowBg: GradientDrawable
    private var startFill = 0
    private var startStroke = 0
    private lateinit var msg: TextView
    private var shownLast = ""
    private var wasActive = false

    private lateinit var togglesCard: LinearLayout
    private lateinit var togglesCardBg: GradientDrawable
    private val toggleDividers = mutableListOf<View>()
    private lateinit var pauseTitle: TextView
    private lateinit var pauseSub: TextView
    private lateinit var pauseSw: PillSwitchView
    private lateinit var homeTitle: TextView
    private lateinit var homeSub: TextView
    private lateinit var homeSw: PillSwitchView
    private lateinit var warnTitle: TextView
    private lateinit var warnSub: TextView
    private lateinit var warnSw: PillSwitchView
    private lateinit var fadeTitle: TextView
    private lateinit var fadeSub: TextView
    private lateinit var fadeSw: PillSwitchView

    private lateinit var btnHyperOsTv: TextView
    private lateinit var btnHistoryTv: TextView
    private lateinit var btnThemeTv: TextView
    private val utilBtns = mutableListOf<Pair<TextView, GradientDrawable>>()

    private val tick = object : Runnable {
        override fun run() {
            render(false)
            handler.postDelayed(this, 1000)
        }
    }

    private class ThemeIconView(context: Context) : View(context) {
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val arcRect = RectF()
        fun setColor(color: Int) {
            strokePaint.color = color
            fillPaint.color = color
            invalidate()
        }
        override fun onDraw(canvas: Canvas) {
            val d = resources.displayMetrics.density
            val cx = width / 2f
            val cy = height / 2f
            val r = 7f * d
            strokePaint.strokeWidth = 1.5f * d
            canvas.drawCircle(cx, cy, r, strokePaint)
            arcRect.set(cx - r, cy - r, cx + r, cy + r)
            canvas.drawArc(arcRect, -90f, 180f, true, fillPaint)
        }
    }

    private class PillSwitchView(context: Context) : View(context) {
        private var pos = 0f
        private var anim: ValueAnimator? = null
        private var activeCol = Color.parseColor("#EAB676")
        private var offTrackCol = Color.parseColor("#2A3140")
        private var thumbOnCol = Color.parseColor("#1E1508")
        private var thumbOffCol = Color.parseColor("#B4BCCB")
        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        private val ev = ArgbEvaluator()

        fun applyColors(accent: Int, offTrack: Int, onAccent: Int, mutedThumb: Int) {
            activeCol = accent; offTrackCol = offTrack; thumbOnCol = onAccent; thumbOffCol = mutedThumb
            invalidate()
        }
        fun setState(on: Boolean, animate: Boolean) {
            anim?.cancel()
            val target = if (on) 1f else 0f
            if (!animate) { pos = target; invalidate(); return }
            anim = ValueAnimator.ofFloat(pos, target).apply {
                duration = 180
                interpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f)
                addUpdateListener { pos = it.animatedValue as Float; invalidate() }
                start()
            }
        }
        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); val r = h / 2f
            rect.set(0f, 0f, w, h)
            trackPaint.color = ev.evaluate(pos, offTrackCol, activeCol) as Int
            canvas.drawRoundRect(rect, r, r, trackPaint)
            val tr = r - h * 0.14f
            thumbPaint.color = ev.evaluate(pos, thumbOffCol, thumbOnCol) as Int
            canvas.drawCircle(r + pos * (w - h), r, tr, thumbPaint)
        }
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun dpi(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun tf(weight: Int): Typeface =
        if (Build.VERSION.SDK_INT >= 28) Typeface.create(Typeface.DEFAULT, weight, false)
        else if (weight >= 600) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    private fun rounded(color: Int, radiusDp: Float, strokeColor: Int = 0, strokeDp: Int = 0): GradientDrawable {
        val d = resources.displayMetrics.density
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusDp * d
            if (strokeDp > 0) setStroke((strokeDp * d).toInt().coerceAtLeast(1), strokeColor)
        }
    }
    private fun mix(a: Int, b: Int, t: Float): Int = ArgbEvaluator().evaluate(t, a, b) as Int
    private fun View.press() {
        setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.96f).scaleY(0.96f).alpha(0.85f).setDuration(110).setInterpolator(easeOut).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(180).setInterpolator(easeOut).start()
            }
            false
        }
    }
    private fun label(text: String, sp: Float, weight: Int, color: Int): TextView = TextView(this).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        typeface = tf(weight)
        setTextColor(color)
        includeFontPadding = false
    }
    private fun dialogBuilder(): AlertDialog.Builder = AlertDialog.Builder(
        this,
        if (theme.isLight) android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
        else android.R.style.Theme_DeviceDefault_Dialog_Alert
    )
    private fun styleDialog(d: AlertDialog) {
        d.window?.setBackgroundDrawable(rounded(theme.card, 20f, theme.hairline, 1))
    }
    private fun fmt(ms: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))
    private fun isActive(): Boolean = prefs.getBoolean("active", false)
    private fun activeMode(): Int = prefs.getInt("active_mode", mode)

    private fun appDotColor(t: AppTarget): Int = when (t) {
        AppTarget.ALL -> theme.accent
        AppTarget.TIKTOK -> Color.parseColor("#FE2C55")
        AppTarget.YOUTUBE -> Color.parseColor("#FF4444")
        AppTarget.INSTAGRAM -> Color.parseColor("#E879F9")
        AppTarget.TWITCH -> Color.parseColor("#A78BFA")
        AppTarget.MUSIC -> Color.parseColor("#34D399")
    }

    private inner class DurationChip(val value: Int) {
        val bgd = rounded(theme.bg, 10f, theme.hairline, 1)
        val tv = TextView(this@MainActivity).apply {
            text = value.toString()
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = tf(500)
            fontFeatureSettings = "tnum"
            background = bgd
            isClickable = true
            press()
        }
        private var on = false
        fun refresh() {
            bgd.setColor(if (on) theme.accent else theme.bg)
            bgd.setStroke(dpi(1), if (on) theme.accent else theme.hairline)
            tv.setTextColor(if (on) theme.onAccent else theme.chipText)
            tv.typeface = tf(if (on) 600 else 500)
        }
        fun set(sel: Boolean) {
            on = sel; refresh()
        }
    }

    private inner class TargetChip(val target: AppTarget) {
        val box = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dpi(38)
            setPadding(dpi(14), dpi(8), dpi(14), dpi(8))
            isClickable = true
            press()
        }
        val bgd = rounded(theme.card, 18f, theme.hairline, 1)
        val dot = View(this@MainActivity)
        val dotBg = GradientDrawable().apply { shape = GradientDrawable.OVAL }
        val tv = label(Strings.targetName(target, lang), 13f, 500, theme.secondary).apply { maxLines = 1 }
        var selected = false

        init {
            box.background = bgd
            dot.background = dotBg
            box.addView(dot, LinearLayout.LayoutParams(dpi(7), dpi(7)))
            box.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dpi(7)
            })
        }
        fun update() {
            tv.text = Strings.targetName(target, lang)
            dotBg.setColor(appDotColor(target))
            bgd.setColor(if (selected) theme.accentSoft else theme.card)
            bgd.setStroke(dpi(1), if (selected) theme.accent else theme.hairline)
            tv.setTextColor(if (selected) theme.textMain else theme.secondary)
            tv.typeface = tf(if (selected) 600 else 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("sleepoff", MODE_PRIVATE)
        theme = AppTheme.fromId(prefs.getString("theme", AppTheme.MOON_SLATE.id))
        lang = prefs.getString("lang", Strings.defaultLang()) ?: Strings.defaultLang()
        targetApp = AppTarget.fromId(prefs.getString("target", AppTarget.ALL.id))
        mode = prefs.getInt("mode", SleepScheduler.MODE_TIMER)
        timerMins = prefs.getInt("timer_mins", 30)
        autoMins = prefs.getInt("auto_mins", 10)
        sens = prefs.getInt("sens", 1)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 201)
        }

        buildUi()
        applyThemeAll()
        applyLanguageAll()
        wasActive = isActive()
        applyActiveUi(wasActive, false)
        applyMode(false)
        syncChips()
        syncTargets()
        syncSens()
        render(true)
    }

    private fun buildUi() {
        val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        val sections = mutableListOf<View>()

        scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(16), dpi(14), dpi(16), dpi(24))
        }
        scroll.addView(root, ViewGroup.LayoutParams(MATCH, WRAP))

        fun add(v: View, topDp: Int, w: Int = MATCH, h: Int = WRAP) {
            root.addView(v, LinearLayout.LayoutParams(w, h).apply { topMargin = dpi(topDp) })
            sections.add(v)
        }

        // 1. Header
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleTv = label(Strings.appTitle(), 22f, 600, theme.textMain).apply { letterSpacing = -0.02f }
        liveDotBg = GradientDrawable().apply { shape = GradientDrawable.OVAL }
        liveDot = View(this).apply { background = liveDotBg }
        titleRow.addView(titleTv, LinearLayout.LayoutParams(WRAP, WRAP))
        titleRow.addView(liveDot, LinearLayout.LayoutParams(dpi(7), dpi(7)).apply { marginStart = dpi(8) })
        titleCol.addView(titleRow)
        subTv = label("", 12f, 400, theme.muted).apply { maxLines = 2 }
        titleCol.addView(subTv, LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dpi(3) })
        topBar.addView(titleCol, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginEnd = dpi(8) })

        themeBtn = FrameLayout(this).apply {
            isClickable = true; press()
            setOnClickListener { showThemePicker() }
        }
        themeBtnBg = rounded(theme.card, 12f, theme.hairline, 1)
        themeBtn.background = themeBtnBg
        themeIcon = ThemeIconView(this)
        themeBtn.addView(themeIcon, FrameLayout.LayoutParams(dpi(20), dpi(20), Gravity.CENTER))
        topBar.addView(themeBtn, LinearLayout.LayoutParams(dpi(42), dpi(42)))

        langBtn = label(lang.uppercase(), 12f, 600, theme.chipText).apply {
            gravity = Gravity.CENTER; isClickable = true; press()
            setOnClickListener { toggleLang() }
        }
        langBtnBg = rounded(theme.card, 12f, theme.hairline, 1)
        langBtn.background = langBtnBg
        topBar.addView(langBtn, LinearLayout.LayoutParams(dpi(42), dpi(42)).apply { marginStart = dpi(6) })
        add(topBar, 0)

        // 2. Permissions strip (Accessibility + DeviceAdmin backup)
        val permRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        accChip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dpi(36)
            setPadding(dpi(12), dpi(6), dpi(14), dpi(6))
            isClickable = true; press()
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        accChipBg = rounded(theme.card, 18f, theme.hairline, 1)
        accChip.background = accChipBg
        accDotBg = GradientDrawable().apply { shape = GradientDrawable.OVAL }
        accDot = View(this).apply { background = accDotBg }
        accChip.addView(accDot, LinearLayout.LayoutParams(dpi(7), dpi(7)))
        accChipText = label("", 12f, 500, theme.textMain).apply { maxLines = 1 }
        accChip.addView(accChipText, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dpi(6) })
        permRow.addView(accChip, LinearLayout.LayoutParams(WRAP, WRAP))

        adminChip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dpi(36)
            setPadding(dpi(12), dpi(6), dpi(14), dpi(6))
            isClickable = true; press()
            setOnClickListener { requestDeviceAdmin() }
        }
        adminChipBg = rounded(theme.card, 18f, theme.hairline, 1)
        adminChip.background = adminChipBg
        adminDotBg = GradientDrawable().apply { shape = GradientDrawable.OVAL }
        adminDot = View(this).apply { background = adminDotBg }
        adminChip.addView(adminDot, LinearLayout.LayoutParams(dpi(7), dpi(7)))
        adminChipText = label("", 12f, 500, theme.textMain).apply { maxLines = 1 }
        adminChip.addView(adminChipText, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dpi(6) })
        permRow.addView(adminChip, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dpi(8) })
        add(permRow, 14)

        // 3. Target app pills (scrollable, zero truncation!)
        val targetBlock = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        targetCapTv = label("", 12f, 500, theme.muted)
        targetBlock.addView(targetCapTv, LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dpi(8) })
        val pScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val pRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        AppTarget.values().forEachIndexed { i, t ->
            val chip = TargetChip(t)
            targetChips[t] = chip
            chip.box.setOnClickListener { selectTarget(t) }
            pRow.addView(chip.box, LinearLayout.LayoutParams(WRAP, WRAP).apply { if (i > 0) marginStart = dpi(8) })
        }
        pScroll.addView(pRow, ViewGroup.LayoutParams(WRAP, WRAP))
        targetBlock.addView(pScroll, LinearLayout.LayoutParams(MATCH, WRAP))
        add(targetBlock, 16)

        // 4. Studio Dial Card
        dialCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(16), dpi(16), dpi(16), dpi(16))
        }
        dialCardBg = rounded(theme.card, 20f, theme.hairline, 1)
        dialCard.background = dialCardBg

        tabs = FrameLayout(this).apply { setPadding(dpi(4), dpi(4), dpi(4), dpi(4)) }
        tabsBg = rounded(theme.bg, 12f, theme.hairline, 1)
        tabs.background = tabsBg
        tabIndicator = View(this)
        tabIndicatorBg = rounded(theme.sel, 8f, theme.hairline, 1)
        tabIndicator.background = tabIndicatorBg
        tabs.addView(tabIndicator, FrameLayout.LayoutParams(0, dpi(34)))
        tabRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tab1 = label("", 13f, 500, theme.muted).apply { gravity = Gravity.CENTER; isClickable = true; setOnClickListener { setMode(0) } }
        tab2 = label("", 13f, 500, theme.muted).apply { gravity = Gravity.CENTER; isClickable = true; setOnClickListener { setMode(1) } }
        tabRow.addView(tab1, LinearLayout.LayoutParams(0, dpi(34), 1f))
        tabRow.addView(tab2, LinearLayout.LayoutParams(0, dpi(34), 1f).apply { marginStart = dpi(4) })
        tabs.addView(tabRow, FrameLayout.LayoutParams(MATCH, dpi(34)))
        tabs.addOnLayoutChangeListener { _, l, _, r, _, _, _, _, _ ->
            val w = ((r - l) - dpi(8) - dpi(4)) / 2
            if (w > 0 && tabIndicator.layoutParams.width != w) tabIndicator.layoutParams = FrameLayout.LayoutParams(w, dpi(34))
            tabIndicator.translationX = if (mode == 0) 0f else (w + dpi(4)).toFloat()
        }
        dialCard.addView(tabs, LinearLayout.LayoutParams(MATCH, dpi(42)))

        // Dial row with -5 / +5 buttons
        val dialRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        minus5Btn = label("−5", 14f, 600, theme.chipText).apply {
            gravity = Gravity.CENTER; fontFeatureSettings = "tnum"; isClickable = true; press()
            setOnClickListener { adjustMins(-5) }
        }
        minus5Bg = rounded(theme.bg, 22f, theme.hairline, 1)
        minus5Btn.background = minus5Bg
        dialRow.addView(minus5Btn, LinearLayout.LayoutParams(dpi(44), dpi(44)))

        ringFrame = FrameLayout(this)
        ring = RingView(this)
        ringFrame.addView(ring, FrameLayout.LayoutParams(MATCH, MATCH))
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        bigText = label("30", 48f, 600, theme.textMain).apply {
            gravity = Gravity.CENTER; fontFeatureSettings = "tnum"; letterSpacing = -0.02f; maxLines = 1
        }
        unitText = label("", 13f, 400, theme.muted).apply { gravity = Gravity.CENTER; maxLines = 1 }
        subDialText = label("", 12f, 500, theme.accent).apply { gravity = Gravity.CENTER; fontFeatureSettings = "tnum"; maxLines = 1 }
        center.addView(bigText, LinearLayout.LayoutParams(WRAP, WRAP))
        center.addView(unitText, LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dpi(2) })
        center.addView(subDialText, LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dpi(6) })
        ringFrame.addView(center, FrameLayout.LayoutParams(MATCH, MATCH, Gravity.CENTER))
        ringFrame.isClickable = true; ringFrame.press()
        ringFrame.setOnClickListener { if (!isActive()) askCustomMinutes() }
        dialRow.addView(ringFrame, LinearLayout.LayoutParams(dpi(212), dpi(212)).apply {
            marginStart = dpi(8); marginEnd = dpi(8)
        })

        plus5Btn = label("+5", 14f, 600, theme.chipText).apply {
            gravity = Gravity.CENTER; fontFeatureSettings = "tnum"; isClickable = true; press()
            setOnClickListener { adjustMins(5) }
        }
        plus5Bg = rounded(theme.bg, 22f, theme.hairline, 1)
        plus5Btn.background = plus5Bg
        dialRow.addView(plus5Btn, LinearLayout.LayoutParams(dpi(44), dpi(44)))
        dialCard.addView(dialRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dpi(16); bottomMargin = dpi(14) })

        // Presets row
        chipsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(5, 10, 15, 30, 45, 60).forEachIndexed { i, v ->
            val c = DurationChip(v)
            chips.add(c)
            c.tv.setOnClickListener { setCurrentMins(v) }
            chipsRow.addView(c.tv, LinearLayout.LayoutParams(0, dpi(38), 1f).apply { if (i > 0) marginStart = dpi(6) })
        }
        dialCard.addView(chipsRow, LinearLayout.LayoutParams(MATCH, dpi(38)))

        // Auto-sleep sensitivity row
        sensRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
        }
        sensLabel = label("", 12f, 400, theme.muted)
        sensRow.addView(sensLabel, LinearLayout.LayoutParams(0, WRAP, 1f))
        (0..2).forEach { lvl ->
            val bgd = rounded(theme.bg, 8f, theme.hairline, 1)
            val tv = label("", 12f, 500, theme.chipText).apply {
                gravity = Gravity.CENTER
                setPadding(dpi(10), dpi(6), dpi(10), dpi(6))
                background = bgd
                isClickable = true; press()
                setOnClickListener {
                    sens = lvl
                    prefs.edit().putInt("sens", lvl).apply()
                    syncSens()
                }
            }
            sensBtns.add(tv to bgd)
            sensRow.addView(tv, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dpi(6) })
        }
        dialCard.addView(sensRow, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dpi(12) })

        add(dialCard, 16)

        // 5. Action Dock
        val dock = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        startBtn = FrameLayout(this).apply {
            isClickable = true; press()
            setOnClickListener { handleStartStop() }
        }
        startBg = rounded(theme.accent, 14f, theme.accent, 1)
        startFill = theme.accent; startStroke = theme.accent
        startBtn.background = startBg
        startText = label("", 15f, 600, theme.onAccent).apply { gravity = Gravity.CENTER }
        startBtn.addView(startText, FrameLayout.LayoutParams(MATCH, MATCH))
        dock.addView(startBtn, LinearLayout.LayoutParams(0, dpi(52), 1.6f))

        lockNowBtn = label("", 14f, 600, theme.redTxt).apply {
            gravity = Gravity.CENTER; isClickable = true; press()
            setOnClickListener { lockNow() }
        }
        lockNowBg = rounded(theme.redBg, 14f, theme.red, 1)
        lockNowBtn.background = lockNowBg
        dock.addView(lockNowBtn, LinearLayout.LayoutParams(0, dpi(52), 1f).apply { marginStart = dpi(8) })
        add(dock, 14)

        msg = label("", 12f, 400, theme.secondary).apply { gravity = Gravity.CENTER; visibility = View.GONE }
        add(msg, 10)

        // 6. Smart Toggles Card
        togglesCard = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        togglesCardBg = rounded(theme.card, 16f, theme.hairline, 1)
        togglesCard.background = togglesCardBg

        fun addToggle(key: String, defaultVal: Boolean, setTitle: (TextView) -> Unit, setSub: (TextView) -> Unit, setSw: (PillSwitchView) -> Unit, addDiv: Boolean) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dpi(16), dpi(12), dpi(16), dpi(12))
                isClickable = true
            }
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val t = label("", 13f, 500, theme.textMain)
            val s = label("", 11f, 400, theme.muted)
            col.addView(t); col.addView(s, LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dpi(2) })
            row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginEnd = dpi(12) })
            val sw = PillSwitchView(this)
            sw.setState(prefs.getBoolean(key, defaultVal), false)
            row.addView(sw, LinearLayout.LayoutParams(dpi(42), dpi(24)))
            row.setOnClickListener {
                val next = !prefs.getBoolean(key, defaultVal)
                prefs.edit().putBoolean(key, next).apply()
                sw.setState(next, true)
            }
            setTitle(t); setSub(s); setSw(sw)
            togglesCard.addView(row, LinearLayout.LayoutParams(MATCH, WRAP))
            if (addDiv) {
                val d = View(this)
                toggleDividers.add(d)
                togglesCard.addView(d, LinearLayout.LayoutParams(MATCH, dpi(1)).apply { marginStart = dpi(16); marginEnd = dpi(16) })
            }
        }
        addToggle("pause_media", true, { pauseTitle = it }, { pauseSub = it }, { pauseSw = it }, true)
        addToggle("go_home", true, { homeTitle = it }, { homeSub = it }, { homeSw = it }, true)
        addToggle("warn_enabled", true, { warnTitle = it }, { warnSub = it }, { warnSw = it }, true)
        addToggle("fade_volume", false, { fadeTitle = it }, { fadeSub = it }, { fadeSw = it }, false)
        add(togglesCard, 14)

        // 7. Utility Row
        val utilRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btnHyperOsTv = utilBtn { showHyperOsDialog() }
        btnHistoryTv = utilBtn { showHistoryDialog() }
        btnThemeTv = utilBtn { showThemePicker() }
        listOf(btnHyperOsTv, btnHistoryTv, btnThemeTv).forEachIndexed { i, b ->
            utilRow.addView(b, LinearLayout.LayoutParams(0, dpi(42), 1f).apply { if (i > 0) marginStart = dpi(8) })
        }
        add(utilRow, 14)

        setContentView(scroll)

        sections.forEachIndexed { i, v ->
            v.alpha = 0f; v.translationY = dp(8f)
            v.animate().alpha(1f).translationY(0f).setStartDelay(35L * i.coerceAtMost(6)).setDuration(260).setInterpolator(easeOut).start()
        }
    }

    private fun utilBtn(onClick: () -> Unit): TextView {
        val bgd = rounded(theme.card, 12f, theme.hairline, 1)
        val t = label("", 12f, 500, theme.secondary).apply {
            gravity = Gravity.CENTER; background = bgd; isClickable = true; press()
            setOnClickListener { onClick() }
        }
        utilBtns.add(t to bgd)
        return t
    }

    private fun applyThemeAll() {
        window.statusBarColor = theme.bg
        window.navigationBarColor = theme.bg
        window.setBackgroundDrawable(ColorDrawable(theme.bg))
        if (Build.VERSION.SDK_INT >= 23) {
            var flags = window.decorView.systemUiVisibility
            flags = if (theme.isLight) flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            else flags and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
            window.decorView.systemUiVisibility = flags
        }
        scroll.setBackgroundColor(theme.bg)
        titleTv.setTextColor(theme.textMain)
        subTv.setTextColor(theme.muted)
        themeIcon.setColor(theme.secondary)
        themeBtnBg.setColor(theme.card); themeBtnBg.setStroke(dpi(1), theme.hairline)
        langBtn.setTextColor(theme.chipText); langBtnBg.setColor(theme.card); langBtnBg.setStroke(dpi(1), theme.hairline)
        accChipBg.setColor(theme.card); accChipBg.setStroke(dpi(1), theme.hairline)
        adminChipBg.setColor(theme.card); adminChipBg.setStroke(dpi(1), theme.hairline)
        targetCapTv.setTextColor(theme.muted)
        targetChips.values.forEach { it.update() }
        dialCardBg.setColor(theme.card); dialCardBg.setStroke(dpi(1), theme.hairline)
        tabsBg.setColor(theme.bg); tabsBg.setStroke(dpi(1), theme.hairline)
        tabIndicatorBg.setColor(theme.sel); tabIndicatorBg.setStroke(dpi(1), theme.hairline)
        minus5Btn.setTextColor(theme.chipText); minus5Bg.setColor(theme.bg); minus5Bg.setStroke(dpi(1), theme.hairline)
        plus5Btn.setTextColor(theme.chipText); plus5Bg.setColor(theme.bg); plus5Bg.setStroke(dpi(1), theme.hairline)
        ring.applyColors(theme.accent, theme.track, theme.sel, theme.card)
        bigText.setTextColor(theme.textMain); unitText.setTextColor(theme.muted); subDialText.setTextColor(theme.accent)
        chips.forEach { it.refresh() }
        sensLabel.setTextColor(theme.muted)
        syncSens()
        lockNowBtn.setTextColor(theme.redTxt); lockNowBg.setColor(theme.redBg); lockNowBg.setStroke(dpi(1), theme.red)
        togglesCardBg.setColor(theme.card); togglesCardBg.setStroke(dpi(1), theme.hairline)
        toggleDividers.forEach { it.setBackgroundColor(theme.hairline) }
        listOf(pauseTitle, homeTitle, warnTitle, fadeTitle).forEach { it.setTextColor(theme.textMain) }
        listOf(pauseSub, homeSub, warnSub, fadeSub).forEach { it.setTextColor(theme.muted) }
        listOf(pauseSw, homeSw, warnSw, fadeSw).forEach { it.applyColors(theme.accent, theme.track, theme.onAccent, theme.muted) }
        utilBtns.forEach { (tv, bgd) -> tv.setTextColor(theme.secondary); bgd.setColor(theme.card); bgd.setStroke(dpi(1), theme.hairline) }
        applyActiveUi(isActive(), false)
        render(false)
    }

    private fun applyLanguageAll() {
        subTv.text = Strings.appSubtitle(lang)
        langBtn.text = lang.uppercase()
        targetCapTv.text = Strings.targetLabel(lang)
        targetChips.values.forEach { it.update() }
        tab1.text = Strings.tabTimer(lang)
        tab2.text = Strings.tabAuto(lang)
        sensLabel.text = Strings.sensLabel(lang)
        syncSens()
        lockNowBtn.text = Strings.lockNowBtn(lang)
        pauseTitle.text = Strings.togglePauseTitle(lang); pauseSub.text = Strings.togglePauseSub(lang)
        homeTitle.text = Strings.toggleHomeTitle(lang); homeSub.text = Strings.toggleHomeSub(lang)
        warnTitle.text = Strings.toggleWarnTitle(lang); warnSub.text = Strings.toggleWarnSub(lang)
        fadeTitle.text = Strings.toggleFadeTitle(lang); fadeSub.text = Strings.toggleFadeSub(lang)
        btnHyperOsTv.text = Strings.btnHyperOs(lang)
        btnHistoryTv.text = Strings.btnHistory(lang)
        btnThemeTv.text = Strings.btnTheme(lang)
        applyActiveUi(isActive(), false)
        render(false)
    }

    private fun toggleLang() {
        lang = if (lang == Strings.LANG_RU) Strings.LANG_EN else Strings.LANG_RU
        prefs.edit().putString("lang", lang).apply()
        applyLanguageAll()
    }

    private fun selectTarget(t: AppTarget) {
        targetApp = t
        prefs.edit().putString("target", t.id).apply()
        syncTargets()
    }

    private fun syncTargets() {
        targetChips.forEach { (t, c) -> c.selected = (t == targetApp); c.update() }
    }

    private fun syncChips() {
        val cur = if (mode == SleepScheduler.MODE_AUTO) autoMins else timerMins
        chips.forEach { it.set(it.value == cur) }
    }

    private fun syncSens() {
        sensBtns.forEachIndexed { i, (tv, bgd) ->
            tv.text = Strings.sensName(i, lang)
            val on = i == sens
            bgd.setColor(if (on) theme.accentSoft else theme.bg)
            bgd.setStroke(dpi(1), if (on) theme.accent else theme.hairline)
            tv.setTextColor(if (on) theme.textMain else theme.muted)
        }
    }

    private fun setMode(m: Int) {
        if (isActive() || m == mode) return
        mode = m
        prefs.edit().putInt("mode", m).apply()
        applyMode(true)
        syncChips()
        render(true)
    }

    private fun applyMode(animate: Boolean) {
        sensRow.visibility = if (mode == SleepScheduler.MODE_AUTO) View.VISIBLE else View.GONE
        val c1 = if (mode == 0) theme.textMain else theme.muted
        val c2 = if (mode == 1) theme.textMain else theme.muted
        tab1.setTextColor(c1); tab2.setTextColor(c2)
        val w = tabIndicator.layoutParams.width
        val x = if (mode == 0) 0f else (w + dpi(4)).toFloat()
        if (animate) tabIndicator.animate().translationX(x).setDuration(200).setInterpolator(easeOut).start()
        else tabIndicator.translationX = x
    }

    private fun setCurrentMins(m: Int) {
        if (isActive()) return
        val clamped = m.coerceIn(if (mode == SleepScheduler.MODE_AUTO) 2 else 1, 720)
        val old = if (mode == SleepScheduler.MODE_AUTO) autoMins else timerMins
        if (mode == SleepScheduler.MODE_AUTO) {
            autoMins = clamped; prefs.edit().putInt("auto_mins", clamped).apply()
        } else {
            timerMins = clamped; prefs.edit().putInt("timer_mins", clamped).apply()
        }
        syncChips()
        numberAnim?.cancel()
        numberAnim = ValueAnimator.ofInt(old, clamped).apply {
            duration = 200; interpolator = easeOut
            addUpdateListener { bigText.text = (it.animatedValue as Int).toString() }
            start()
        }
        render(true)
    }

    private fun adjustMins(delta: Int) {
        if (isActive()) {
            if (SleepScheduler.extendByMinutes(this, delta)) {
                showMsg(Strings.msgExtended(delta, lang))
                render(true)
            }
            return
        }
        val cur = if (mode == SleepScheduler.MODE_AUTO) autoMins else timerMins
        setCurrentMins(cur + delta)
    }

    private fun askCustomMinutes() {
        val cur = if (mode == SleepScheduler.MODE_AUTO) autoMins else timerMins
        val et = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(cur.toString())
            setSelection(text.length)
            setTextColor(theme.textMain)
            setPadding(dpi(12), dpi(12), dpi(12), dpi(12))
            background = rounded(theme.sel, 10f, theme.hairline, 1)
        }
        val box = FrameLayout(this).apply { setPadding(dpi(20), dpi(12), dpi(20), dpi(4)); addView(et) }
        val d = dialogBuilder()
            .setTitle(Strings.customMinTitle(lang))
            .setView(box)
            .setPositiveButton(Strings.ok(lang)) { _, _ ->
                et.text.toString().toIntOrNull()?.let { setCurrentMins(it) }
            }
            .setNegativeButton(Strings.cancel(lang), null)
            .create()
        styleDialog(d); d.show()
    }

    private fun handleStartStop() {
        if (isActive()) {
            SleepScheduler.stopAll(this)
            showMsg(Strings.msgStopped(lang))
            render(true)
            return
        }
        if (!SleepScheduler.canLockScreen(this)) {
            showMsg(Strings.msgNeedLockPerm(lang))
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }
        if (mode == SleepScheduler.MODE_AUTO) {
            SleepScheduler.startAutoSleep(this)
            showMsg(Strings.msgStartedAuto(lang))
        } else {
            if (!SleepScheduler.canScheduleExact(this)) {
                SleepScheduler.openExactAlarmSettings(this)
                return
            }
            SleepScheduler.startTimer(this, timerMins)
            showMsg(Strings.msgStartedTimer(lang))
        }
        render(true)
    }

    private fun lockNow() {
        val ok = SleepScheduler.executeSleep(this)
        if (!ok) {
            showMsg(Strings.msgLockFailed(lang))
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun requestDeviceAdmin() {
        val cn = ComponentName(this, SleepDeviceAdmin::class.java)
        val i = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, cn)
        try { startActivity(i) } catch (_: Exception) {}
    }

    private fun showThemePicker() {
        val list = AppTheme.values()
        val names = list.map { Strings.themeName(it, lang) }.toTypedArray()
        val d = dialogBuilder()
            .setTitle(Strings.themeTitle(lang))
            .setSingleChoiceItems(names, list.indexOf(theme)) { dlg, idx ->
                theme = list[idx]
                prefs.edit().putString("theme", theme.id).apply()
                applyThemeAll(); dlg.dismiss()
            }
            .setNegativeButton(Strings.cancel(lang), null)
            .create()
        styleDialog(d); d.show()
    }

    private fun showHyperOsDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(20), dpi(12), dpi(20), dpi(8))
            addView(label(Strings.hyperOsBody(lang), 13.5f, 400, theme.secondary).apply { setLineSpacing(0f, 1.3f) })
        }
        val d = dialogBuilder()
            .setTitle(Strings.hyperOsTitle(lang))
            .setView(box)
            .setPositiveButton(Strings.hyperOsBattery(lang)) { _, _ ->
                try {
                    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                    if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                        startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
                    } else startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                } catch (_: Exception) {
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                }
            }
            .setNeutralButton(Strings.hyperOsApp(lang)) { _, _ ->
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            }
            .setNegativeButton(Strings.cancel(lang), null)
            .create()
        styleDialog(d); d.show()
    }

    private fun showHistoryDialog() {
        val items = SleepScheduler.getHistory(this)
        val txt = if (items.isEmpty()) Strings.historyEmpty(lang) else items.joinToString("\n")
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(20), dpi(12), dpi(20), dpi(8))
            addView(label(txt, 13f, 400, theme.secondary).apply { fontFeatureSettings = "tnum"; setLineSpacing(0f, 1.4f) })
        }
        val d = dialogBuilder()
            .setTitle(Strings.historyTitle(lang))
            .setView(box)
            .setPositiveButton(Strings.ok(lang), null)
            .setNeutralButton(Strings.clear(lang)) { _, _ -> SleepScheduler.clearHistory(this) }
            .create()
        styleDialog(d); d.show()
    }

    private fun render(animate: Boolean) {
        val active = isActive()
        val aMode = activeMode()
        if (active != wasActive) {
            wasActive = active
            applyActiveUi(active, true)
        }

        val now = System.currentTimeMillis()
        val big: String; val unit: String; val sub: String; val target: Float; val sp: Float
        if (active && aMode == SleepScheduler.MODE_TIMER) {
            val planned = prefs.getLong("planned", now)
            val total = prefs.getLong("total", 1L).coerceAtLeast(1L)
            val rem = (planned - now).coerceAtLeast(0L)
            val s = (rem + 999) / 1000
            val h = s / 3600; val m = (s % 3600) / 60; val sec = s % 60
            big = if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
            sp = if (h > 0) 30f else 40f
            unit = Strings.remaining(lang)
            sub = Strings.offAt(fmt(planned), lang)
            target = (rem.toFloat() / total).coerceIn(0f, 1f)
        } else if (active && aMode == SleepScheduler.MODE_AUTO) {
            val idleMs = prefs.getLong("idle_elapsed_ms", 0L)
            val goalMs = autoMins * 60_000L
            val leftMs = (goalMs - idleMs).coerceAtLeast(0L)
            val s = (leftMs + 999) / 1000
            big = "%02d:%02d".format(s / 60, s % 60)
            sp = 40f
            unit = Strings.autoWatching(lang)
            sub = Strings.autoIdleSub(lang)
            target = (leftMs.toFloat() / goalMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
        } else {
            val cur = if (mode == SleepScheduler.MODE_AUTO) autoMins else timerMins
            big = cur.toString()
            sp = 50f
            unit = Strings.minWord(cur, lang)
            sub = if (mode == SleepScheduler.MODE_AUTO) Strings.autoIdleSub(lang)
            else Strings.offAt(fmt(now + cur * 60_000L), lang)
            target = (cur / 60f).coerceIn(0f, 1f)
        }

        if (numberAnim?.isRunning != true) bigText.text = big
        if (sp != bigSp) { bigSp = sp; bigText.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp) }
        unitText.text = unit
        subDialText.text = sub

        if (active) {
            ring.animateTo(target, 1000L, LinearInterpolator()); ringTarget = target
        } else if (animate || abs(target - ringTarget) > 0.002f) {
            ring.animateTo(target, if (animate) 380L else 200L, easeOut); ringTarget = target
        }

        val accOk = SleepAccessibilityService.isEnabled(this)
        accDotBg.setColor(if (accOk) theme.green else theme.red)
        accChipText.text = if (accOk) Strings.permAccOk(lang) else Strings.permAccOff(lang)
        accChipText.setTextColor(if (accOk) theme.textMain else theme.redTxt)

        val admOk = SleepScheduler.isDeviceAdminActive(this)
        adminDotBg.setColor(if (admOk) theme.green else theme.muted)
        adminChipText.text = if (admOk) Strings.permAdminOk(lang) else Strings.permAdminOff(lang)
        adminChipText.setTextColor(if (admOk) theme.textMain else theme.muted)

        liveDotBg.setColor(if (active) theme.green else theme.muted)
        startPulse(active)

        val last = prefs.getString("last", "") ?: ""
        if (!active && last.isNotEmpty() && last != shownLast) {
            shownLast = last
            showMsg(last)
        }
    }

    private fun applyActiveUi(active: Boolean, animate: Boolean) {
        val a = if (active) 0.45f else 1f
        for (v in listOf<View>(tabRow, chipsRow)) {
            if (animate) v.animate().alpha(a).setDuration(200).setInterpolator(easeOut).start() else v.alpha = a
        }
        startText.text = when {
            active -> Strings.stopBtn(lang)
            mode == SleepScheduler.MODE_AUTO -> Strings.startAuto(lang)
            else -> Strings.startTimer(lang)
        }
        val toFill = if (active) theme.sel else theme.accent
        val toStroke = theme.accent
        val toTxt = if (active) theme.accent else theme.onAccent
        if (!animate) {
            startFill = toFill; startStroke = toStroke
            startBg.setColor(toFill); startBg.setStroke(dpi(1), toStroke); startText.setTextColor(toTxt)
        } else {
            val f0 = startFill; val t0 = startText.currentTextColor
            startFill = toFill; startStroke = toStroke
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 200; interpolator = easeOut
                addUpdateListener {
                    startBg.setColor(mix(f0, toFill, it.animatedFraction))
                    startText.setTextColor(mix(t0, toTxt, it.animatedFraction))
                }
                start()
            }
        }
        ring.setActive(active)
    }

    private fun startPulse(on: Boolean) {
        if (!on) { livePulse?.cancel(); livePulse = null; liveDot.alpha = 0.6f; return }
        if (livePulse != null) return
        livePulse = ObjectAnimator.ofPropertyValuesHolder(liveDot, PropertyValuesHolder.ofFloat("alpha", 1f, 0.35f)).apply {
            duration = 850; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; start()
        }
    }

    private fun showMsg(s: String) {
        msg.animate().cancel()
        if (s.isEmpty()) { msg.animate().alpha(0f).setDuration(150).withEndAction { msg.visibility = View.GONE }.start(); return }
        msg.text = s; msg.visibility = View.VISIBLE; msg.alpha = 0f; msg.translationY = dp(4f)
        msg.animate().alpha(1f).translationY(0f).setDuration(200).setInterpolator(easeOut).start()
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tick)
        livePulse?.cancel(); livePulse = null
    }
}
