package com.focuslock.app.ui

import android.content.res.ColorStateList
import android.widget.Button
import com.focuslock.app.R
import com.google.android.material.button.MaterialButton

/** Makes [options] behave as a single choice; the chosen one is outlined and solid. */
class Choices<T>(private val options: Map<Button, T>, initial: T) {

    var selected: T = initial
        private set

    init {
        options.forEach { (button, value) -> button.setOnClickListener { select(value) } }
        select(initial)
    }

    fun select(value: T) {
        selected = value
        options.forEach { (button, option) ->
            val chosen = option == value
            button.isSelected = chosen
            button.alpha = if (chosen) 1f else 0.55f
            (button as? MaterialButton)?.apply {
                strokeColor = ColorStateList.valueOf(context.themeColor(R.attr.flText))
                strokeWidth = context.dp(if (chosen) 3 else 1)
            }
        }
    }
}
