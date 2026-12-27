package com.tourterrain.septante30

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

/**
 * Barre de défilement rapide toujours visible pour la liste des intitulés.
 *
 * RecyclerView ne fournit pas de poignée saisissable permanente : ce rail
 * reste donc affiché en permanence, avec des repères numérotés (1, 10, 20,
 * 30, 40 pour la liste complète). On peut le toucher ou le glisser pour
 * sauter directement à l'item correspondant.
 */
class FastScrollBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var onScrub: ((Float) -> Unit)? = null

    var itemCount: Int = 0
        set(value) {
            field = value.coerceAtLeast(0)
            invalidate()
        }

    private var progress: Float = 0f
    private var currentPosition: Int = 1
    private var dragging: Boolean = false

    private val density: Float = resources.displayMetrics.density
    private fun dp(value: Float): Float = value * density

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.border_subtle)
        style = Paint.Style.FILL
    }
    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.accent_blue)
        style = Paint.Style.FILL
    }
    private val gripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        strokeWidth = dp(1.6f)
        strokeCap = Paint.Cap.ROUND
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_muted)
        textSize = dp(9f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val thumbTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = dp(10f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    init {
        contentDescription = "Barre de défilement rapide des intitulés"
        isClickable = true
        isFocusable = true
    }

    fun setProgress(newProgress: Float, position: Int, count: Int) {
        progress = newProgress.coerceIn(0f, 1f)
        currentPosition = position.coerceAtLeast(1)
        itemCount = count
        invalidate()
    }

    private fun thumbHeight(): Float = dp(if (dragging) 62f else 54f)

    private fun progressForY(y: Float): Float {
        val halfThumb = thumbHeight() / 2f
        val usable = (height - thumbHeight()).coerceAtLeast(1f)
        return ((y - halfThumb) / usable).coerceIn(0f, 1f)
    }

    private fun thumbCenterY(): Float {
        val halfThumb = thumbHeight() / 2f
        val usable = (height - thumbHeight()).coerceAtLeast(0f)
        return halfThumb + progress * usable
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return

        val trackCenterX = width - dp(13f)
        val trackHalfWidth = dp(2.5f)
        val track = RectF(
            trackCenterX - trackHalfWidth,
            dp(4f),
            trackCenterX + trackHalfWidth,
            height - dp(4f)
        )
        canvas.drawRoundRect(track, dp(3f), dp(3f), trackPaint)

        // Repères numérotés toujours visibles à gauche du rail.
        if (itemCount > 1) {
            val marks = linkedSetOf(
                1,
                (itemCount / 4).coerceAtLeast(1),
                (itemCount / 2).coerceAtLeast(1),
                (itemCount * 3 / 4).coerceAtLeast(1),
                itemCount
            )
            val labelX = dp(8f)
            val baselineOffset = -(labelPaint.descent() + labelPaint.ascent()) / 2f
            for (mark in marks) {
                val fraction = (mark - 1).toFloat() / (itemCount - 1).toFloat()
                val y = thumbHeight() / 2f +
                    fraction * (height - thumbHeight()).coerceAtLeast(0f)
                canvas.drawText(mark.toString(), labelX, y + baselineOffset, labelPaint)
            }
        }

        // Poignée saisissable, avec le numéro de l'item courant.
        val centerY = thumbCenterY()
        val thumbWidth = dp(if (dragging) 24f else 21f)
        val thumb = RectF(
            trackCenterX - thumbWidth / 2f,
            centerY - thumbHeight() / 2f,
            trackCenterX + thumbWidth / 2f,
            centerY + thumbHeight() / 2f
        )
        canvas.drawRoundRect(thumb, dp(11f), dp(11f), thumbPaint)

        val number = currentPosition.coerceAtMost(itemCount.coerceAtLeast(1))
        val textBaseline = centerY -
            (thumbTextPaint.descent() + thumbTextPaint.ascent()) / 2f - dp(7f)
        canvas.drawText(number.toString(), trackCenterX, textBaseline, thumbTextPaint)

        // Trois traits de préhension sous le numéro.
        val gripHalf = dp(4.5f)
        for (i in -1..1) {
            val y = centerY + dp(8f) + i * dp(5f)
            canvas.drawLine(
                trackCenterX - gripHalf, y,
                trackCenterX + gripHalf, y,
                gripPaint
            )
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                dragging = true
                progress = progressForY(event.y)
                if (itemCount > 1) {
                    currentPosition = 1 +
                        (progress * (itemCount - 1)).roundToInt()
                }
                onScrub?.invoke(progress)
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
                invalidate()
                performClick()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
