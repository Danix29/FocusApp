package com.focuslock.app.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.focuslock.app.R

/** An ivory die with pips. */
class DieView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    var face: Int = 6
        set(value) {
            field = value.coerceIn(1, 6)
            contentDescription = "Dado: $field"
            invalidate()
        }

    private val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.textPrimary) }
    private val pip = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.ink) }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat()
        canvas.drawRoundRect(0f, 0f, size, size, size * 0.18f, size * 0.18f, body)
        PIPS.getValue(face).forEach { (column, row) ->
            canvas.drawCircle(size * (0.25f + 0.25f * column), size * (0.25f + 0.25f * row), size * 0.085f, pip)
        }
    }

    private companion object {
        val PIPS = mapOf(
            1 to listOf(1 to 1),
            2 to listOf(0 to 0, 2 to 2),
            3 to listOf(0 to 0, 1 to 1, 2 to 2),
            4 to listOf(0 to 0, 2 to 0, 0 to 2, 2 to 2),
            5 to listOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2),
            6 to listOf(0 to 0, 2 to 0, 0 to 1, 2 to 1, 0 to 2, 2 to 2)
        )
    }
}
