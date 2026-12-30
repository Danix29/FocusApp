package com.focuslock.app.data

import android.content.Context
import android.content.SharedPreferences

object Prefs : RestrictionStore {
    private const val FILE = "focuslock_prefs"
    private const val ACTIVE = ""
    private const val PENDING = "pending_"
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    }

    override var settings: GameSettings
        get() = readSettings(ACTIVE)
        set(value) = prefs.edit().apply { putSettings(ACTIVE, value) }.apply()

    override var pendingSettings: GameSettings?
        get() = if (prefs.contains(PENDING + "daily_bank_minutes")) readSettings(PENDING) else null
        set(value) {
            val editor = prefs.edit()
            if (value == null) {
                SETTING_KEYS.forEach { editor.remove(PENDING + it) }
            } else {
                editor.putSettings(PENDING, value)
            }
            editor.apply()
        }

    override var balanceMillis: Long
        get() = prefs.getLong("balance_millis", 0L)
        set(value) = prefs.edit().putLong("balance_millis", value).apply()

    override var earnedTodayMinutes: Int
        get() = prefs.getInt("earned_today_minutes", 0)
        set(value) = prefs.edit().putInt("earned_today_minutes", value).apply()

    override var lastResetDay: Int
        get() = prefs.getInt("last_reset_day", 0)
        set(value) = prefs.edit().putInt("last_reset_day", value).apply()

    override var blockedApps: Set<String>
        get() = prefs.getStringSet("blocked_apps", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("blocked_apps", value).apply()

    private val SETTING_KEYS =
        listOf("daily_bank_minutes", "daily_earn_cap_minutes", "win_probability_percent", "daily_reset_hour")

    private fun readSettings(prefix: String): GameSettings {
        val default = GameSettings()
        return GameSettings(
            prefs.getInt(prefix + SETTING_KEYS[0], default.dailyBankMinutes),
            prefs.getInt(prefix + SETTING_KEYS[1], default.dailyEarnCapMinutes),
            prefs.getInt(prefix + SETTING_KEYS[2], default.winProbabilityPercent),
            prefs.getInt(prefix + SETTING_KEYS[3], default.dailyResetHour)
        )
    }

    private fun SharedPreferences.Editor.putSettings(prefix: String, value: GameSettings) {
        putInt(prefix + SETTING_KEYS[0], value.dailyBankMinutes)
        putInt(prefix + SETTING_KEYS[1], value.dailyEarnCapMinutes)
        putInt(prefix + SETTING_KEYS[2], value.winProbabilityPercent)
        putInt(prefix + SETTING_KEYS[3], value.dailyResetHour)
    }
}
