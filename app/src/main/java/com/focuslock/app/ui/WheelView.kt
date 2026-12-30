package com.focuslock.app.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import com.focuslock.app.R
import com.focuslock.app.games.Roulette

/** A European wheel. The number under the top pointer is the result. */
class WheelView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var turn = 0f
    private val sweep = 360f / Roulette.WHEEL.size
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val digits = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.themeColor(R.attr.flText)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    /** Spins several turns and stops with [number] at the top. */
    fun spinTo(number: Int, durationMs: Long) {
        val target = -Roulette.WHEEL.indexOf(number) * sweep
        val current = turn.mod(360f)
        val start = turn
        val distance = 360f * 4 + (target - current).mod(360f)
        android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = android.view.animation.DecelerateInterpolator(1.6f)
            addUpdateListener {
                turn = start + distance * it.animatedValue as Float
                invalidate()
            }
            start()
        }
        contentDescription = "Ruleta: $number"
    }

    override fun onDraw(canvas: Canvas) {
        val radius = minOf(width, height) / 2f
        val center = radius
        val bounds = RectF(0f, 0f, radius * 2, radius * 2)
        digits.textSize = radius * 0.11f

        canvas.save()
        canvas.rotate(turn, center, center)
        Roulette.WHEEL.forEachIndexed { index, number ->
            fill.color = context.getColor(
                when {
                    number == 0 -> R.color.success
                    number in Roulette.RED_NUMBERS -> R.color.cardRed
                    else -> R.color.cardBlack
                }
            )
            canvas.drawArc(bounds, -90f - sweep / 2 + index * sweep, sweep, true, fill)
            canvas.save()
            canvas.rotate(index * sweep, center, center)
            canvas.drawText(number.toString(), center, radius * 0.17f, digits)
            canvas.restore()
        }
        canvas.restore()

        fill.color = context.getColor(R.color.felt)
        canvas.drawCircle(center, center, radius * 0.6f, fill)
        fill.color = context.themeColor(R.attr.flHighlight)
        canvas.drawCircle(center, center, radius * 0.12f, fill)
        val pointer = Path().apply {
            moveTo(center, radius * 0.24f)
            lineTo(center - radius * 0.07f, radius * 0.38f)
            lineTo(center + radius * 0.07f, radius * 0.38f)
            close()
        }
        canvas.drawPath(pointer, fill)
    }
}
