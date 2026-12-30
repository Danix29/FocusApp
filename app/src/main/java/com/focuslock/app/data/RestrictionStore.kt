package com.focuslock.app.data

data class GameSettings(
    val dailyBankMinutes: Int = 30,
    val dailyEarnCapMinutes: Int = 15,
    val winProbabilityPercent: Int = 45,
    val dailyResetHour: Int = 4
)

/** State the restriction rules read and write. */
interface RestrictionStore {
    var settings: GameSettings
    /** Saved by the user but not applied until the next daily reset. */
    var pendingSettings: GameSettings?
    var balanceMillis: Long
    var earnedTodayMinutes: Int
    var lastResetDay: Int
    var blockedApps: Set<String>
}

interface SessionLog {
    fun insertGameSession(gameType: String, won: Boolean, betMin: Int, balanceAfterMin: Int)
}
