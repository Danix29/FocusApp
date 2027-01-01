package com.focuslock.app.ui

import android.content.Context
import android.util.TypedValue
import com.focuslock.app.R

/** The looks the player can choose. [id] is what gets stored. */
enum class AppTheme(val id: String, val label: String, val style: Int) {
    FELT("felt", "Tapete", R.style.Theme_FocusLock),
    MIDNIGHT("midnight", "Medianoche", R.style.Theme_FocusLock_Midnight),
    BURGUNDY("burgundy", "Burdeos", R.style.Theme_FocusLock_Burgundy),
    LIGHT("light", "Claro", R.style.Theme_FocusLock_Light),
    CARBON("carbon", "Carbón", R.style.Theme_FocusLock_Carbon),
    OCEAN("ocean", "Océano", R.style.Theme_FocusLock_Ocean);

    companion object {
        fun fromId(id: String?) = values().firstOrNull { it.id == id } ?: FELT

        private fun prefs(context: Context) = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)

        fun current(context: Context) = fromId(prefs(context).getString("theme", null))

        fun choose(context: Context, theme: AppTheme) = prefs(context).edit().putString("theme", theme.id).apply()
    }
}

/** The colour the running theme gives to [attribute]. */
fun Context.themeColor(attribute: Int): Int =
    TypedValue().also { theme.resolveAttribute(attribute, it, true) }.data
