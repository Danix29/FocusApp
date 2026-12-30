package com.focuslock.app.ui

import android.widget.Button

/** Makes [options] behave as a single choice; the chosen one is ticked and solid. */
class Choices<T>(private val options: Map<Button, T>, initial: T) {

    var selected: T = initial
        private set
    private val labels = options.keys.associateWith { it.text.toString() }

    init {
        options.forEach { (button, value) -> button.setOnClickListener { select(value) } }
        select(initial)
    }

    fun select(value: T) {
        selected = value
        options.forEach { (button, option) ->
            val chosen = option == value
            button.isSelected = chosen
            button.text = if (chosen) "✓ ${labels[button]}" else labels[button]
            button.alpha = if (chosen) 1f else 0.6f
        }
    }
}
