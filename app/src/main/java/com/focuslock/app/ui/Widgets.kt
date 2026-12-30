package com.focuslock.app.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.focuslock.app.R
import com.google.android.material.button.MaterialButton

/** Builders for the online screens, whose content depends on server data. */
fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

fun Context.column(): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
}

fun Context.page(content: LinearLayout): ScrollView = ScrollView(this).apply {
    setBackgroundResource(R.drawable.bg_felt)
    isFillViewport = true
    content.setPadding(dp(20), dp(20), dp(20), dp(20))
    addView(content)
}

fun LinearLayout.label(value: String, size: Float = 16f, color: Int = R.attr.flText, title: Boolean = false): TextView =
    TextView(context).also {
        it.text = value
        it.textSize = size
        it.gravity = Gravity.CENTER
        it.setTextColor(context.themeColor(color))
        if (title) it.typeface = Typeface.create("serif", Typeface.BOLD)
        addView(it, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = context.dp(12) })
    }

fun LinearLayout.action(value: String, secondary: Boolean = false, onClick: () -> Unit): Button {
    val style = if (secondary) com.google.android.material.R.attr.materialButtonOutlinedStyle else com.google.android.material.R.attr.materialButtonStyle
    return MaterialButton(context, null, style).also {
        it.text = value
        it.isAllCaps = false
        it.letterSpacing = 0f
        it.cornerRadius = context.dp(14)
        it.textSize = 17f
        it.minHeight = context.dp(52)
        if (secondary) {
            it.setTextColor(context.themeColor(R.attr.flText))
            it.strokeColor = ColorStateList.valueOf(context.themeColor(com.google.android.material.R.attr.colorPrimary))
        }
        it.setOnClickListener { onClick() }
        addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = context.dp(6) })
    }
}

fun LinearLayout.actions(vararg buttons: Pair<String, () -> Unit>) {
    val row = LinearLayout(context).apply { isBaselineAligned = false }
    buttons.forEach { (value, onClick) ->
        val cell = context.column()
        cell.action(value, onClick = onClick).setPadding(context.dp(2), 0, context.dp(2), 0)
        row.addView(cell, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginEnd = context.dp(4) })
    }
    addView(row, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
}
