package com.example.sleepoff

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.view.animation.Interpolator
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.sin

class RingView(context: Context) : View(context) {

    var progress = 0f
        private set

    private var progressAnim: ValueAnimator? = null
    private var accentColor = Color.parseColor("#EAB676")
    private var trackColor = Color.parseColor("#1E232E")
    private var tickColor = Color.parseColor("#2A3140")
    private var cutoutColor = Color.parseColor("#12151C")
    private var isActive = false

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val tipCutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val tipFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rect = RectF()

    fun applyColors(accent: Int, trackCol: Int, tickCol: Int, cardCol: Int) {
        accentColor = accent
        trackColor = trackCol
        tickColor = tickCol
        cutoutColor = cardCol
        trackPaint.color = trackColor
        arcPaint.color = accentColor
        tipCutoutPaint.color = cutoutColor
        tipFillPaint.color = accentColor
        invalidate()
    }

    fun animateTo(target: Float, duration: Long, interpolator: Interpolator = LinearInterpolator()) {
        progressAnim?.cancel()
        progressAnim = ValueAnimator.ofFloat(progress, target).apply {
            this.duration = duration
            this.interpolator = interpolator
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun setActive(on: Boolean) {
        isActive = on
        invalidate()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        progressAnim?.cancel()
    }

    override fun onDraw(canvas: Canvas) {
        val size = width.coerceAtMost(height).toFloat()
        if (size <= 0f) return
        val s = size / 212f
        val cx = width / 2f
        val cy = height / 2f
        val r = 92f * s

        val tickIn = 76f * s
        val tickOut = 80f * s
        val lit = (progress * 48f).toInt()
        for (i in 0 until 48) {
            val isQuarter = i % 12 == 0
            val isMajor = i % 4 == 0
            val angle = Math.toRadians(i * 7.5 - 90.0)
            val extra = if (isQuarter) 4f * s else if (isMajor) 2f * s else 0f
            tickPaint.strokeWidth = (if (isQuarter) 1.8f else 1.1f) * s
            if (isActive && i < lit) {
                tickPaint.color = accentColor
                tickPaint.alpha = if (isMajor) 210 else 110
            } else {
                tickPaint.color = tickColor
                tickPaint.alpha = if (isQuarter) 220 else if (isMajor) 140 else 75
            }
            canvas.drawLine(
                cx + ((tickIn - extra) * cos(angle)).toFloat(),
                cy + ((tickIn - extra) * sin(angle)).toFloat(),
                cx + (tickOut * cos(angle)).toFloat(),
                cy + (tickOut * sin(angle)).toFloat(),
                tickPaint
            )
        }

        val strokeW = (if (isActive) 10f else 8.5f) * s
        trackPaint.strokeWidth = strokeW
        arcPaint.strokeWidth = strokeW
        canvas.drawCircle(cx, cy, r, trackPaint)

        rect.set(cx - r, cy - r, cx + r, cy + r)
        if (progress > 0.002f) {
            val sweep = 360f * progress
            canvas.drawArc(rect, -90f, sweep, false, arcPaint)
            val tip = Math.toRadians((sweep - 90f).toDouble())
            val tx = cx + (r * cos(tip)).toFloat()
            val ty = cy + (r * sin(tip)).toFloat()
            canvas.drawCircle(tx, ty, 7.2f * s, tipCutoutPaint)
            canvas.drawCircle(tx, ty, 4.2f * s, tipFillPaint)
        }
    }
}
