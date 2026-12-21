package com.tourterrain.septante30

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class TallyView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var count: Int = 0
        set(value) {
            field = value.coerceAtLeast(0)
            invalidate()
        }

    var strokeColor: Int = 0xFF8DE5B0.toInt()
        set(value) {
            field = value
            linePaint.color = value
            textPaint.color = value
            invalidate()
        }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF8DE5B0.toInt()
        strokeWidth = 4.2f
        strokeCap = Paint.Cap.ROUND
    }

    private val slashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF2C94C.toInt()
        strokeWidth = 4.2f
        strokeCap = Paint.Cap.ROUND
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFA6B4C4.toInt()
        textSize = 26f
        textAlign = Paint.Align.LEFT
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val topY = h * 0.18f
        val botY = h * 0.82f

        if (count == 0) {
            textPaint.color = 0x55A6B4C4
            textPaint.textSize = (h * 0.34f).coerceIn(18f, 28f)
            canvas.drawText("—", 8f, h * 0.62f, textPaint)
            return
        }

        val density = resources.displayMetrics.density
        linePaint.strokeWidth = 2.0f * density
        slashPaint.strokeWidth = 2.1f * density

        val stickGap = 5.5f * density
        val groupGap = 9.5f * density
        val maxVisual = 20
        val drawCount = count.coerceAtMost(maxVisual)
        val groups = drawCount / 5
        val rem = drawCount % 5

        var x = 6f * density
        for (g in 0 until groups) {
            val startX = x
            for (s in 0 until 4) {
                canvas.drawLine(x, topY, x, botY, linePaint)
                x += stickGap
            }
            val endX = x - stickGap
            canvas.drawLine(startX - 2f * density, botY - 2f * density, endX + 2f * density, topY + 2f * density, slashPaint)
            x += groupGap - stickGap
            if (x > w - 26f * density) break
        }

        for (s in 0 until rem) {
            if (x > w - 18f * density) break
            canvas.drawLine(x, topY, x, botY, linePaint)
            x += stickGap
        }

        if (count > maxVisual) {
            textPaint.color = strokeColor
            textPaint.textSize = (h * 0.36f).coerceIn(18f, 30f)
            canvas.drawText("+${count - maxVisual}", x + 3f * density, h * 0.65f, textPaint)
        }
    }
}
