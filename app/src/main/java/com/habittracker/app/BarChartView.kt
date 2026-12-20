package com.habittracker.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

/** Minimal bar chart: one bar per value, optional sparse labels underneath. */
class BarChartView(ctx: Context) : View(ctx) {
    private var values: LongArray = LongArray(0)
    private var labels: List<String> = emptyList()
    private var labelEvery = 1
    private val d = resources.displayMetrics.density

    private val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4F9DFF") }
    private val peak = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF8A4F") }
    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22FFFFFF") }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#99FFFFFF"); textSize = 10 * d; textAlign = Paint.Align.CENTER
    }

    fun setData(values: LongArray, labels: List<String>, labelEvery: Int = 1) {
        this.values = values; this.labels = labels; this.labelEvery = labelEvery
        invalidate()
    }

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(MeasureSpec.getSize(w), (150 * d).toInt())
    }

    override fun onDraw(c: Canvas) {
        if (values.isEmpty()) return
        val labelH = 16 * d
        val chartH = height - labelH
        val slot = width.toFloat() / values.size
        val gap = slot * 0.2f
        val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
        val peakIdx = values.indices.maxByOrNull { values[it] } ?: -1
        val r = 3 * d
        for (i in values.indices) {
            val left = i * slot + gap / 2
            val right = (i + 1) * slot - gap / 2
            c.drawRoundRect(RectF(left, 0f, right, chartH), r, r, track)
            val h = chartH * values[i] / max
            if (h > 0) c.drawRoundRect(RectF(left, chartH - h, right, chartH), r, r,
                if (i == peakIdx) peak else bar)
            if (i % labelEvery == 0 && i < labels.size)
                c.drawText(labels[i], (left + right) / 2, height - 3 * d, text)
        }
    }
}
