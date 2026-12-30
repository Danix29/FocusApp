package com.focuslock.app.data

/** State and settings the restriction rules read and write. */
interface RestrictionStore {
    var winProbabilityPercent: Int
    var freeWindowMinutes: Int
    var penaltyMultiplierPercent: Int
    var basePenaltyMinutes: Int
    var maxPenaltyMinutes: Int
    var dailyResetHour: Int
    var currentPenaltyMinutes: Int
    var freeWindowEndsAt: Long
    var retryAvailableAt: Long
    var lastResetEpochDay: Long
    var lossStreak: Int
    var blockedApps: Set<String>
    /** Game type of a dealt hand whose result is not recorded yet. */
    var pendingGame: String?
}

interface SessionLog {
    fun insertGameSession(gameType: String, won: Boolean, penaltyBeforeMin: Int, penaltyAfterMin: Int)
}
