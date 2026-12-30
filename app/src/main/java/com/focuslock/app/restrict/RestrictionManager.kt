package com.focuslock.app.restrict

import com.focuslock.app.data.Prefs
import com.focuslock.app.data.RestrictionStore
import com.focuslock.app.data.SessionLog
import java.util.Calendar

object RestrictionManager {

    private lateinit var log: SessionLog
    private lateinit var store: RestrictionStore
    private lateinit var clock: () -> Long

    fun init(
        sessionLog: SessionLog,
        restrictionStore: RestrictionStore = Prefs,
        now: () -> Long = System::currentTimeMillis
    ) {
        log = sessionLog
        store = restrictionStore
        clock = now
    }

    fun isFree(): Boolean {
        maybeDailyReset()
        return clock() < store.freeWindowEndsAt
    }

    fun isSelected(packageName: String): Boolean = store.blockedApps.contains(packageName)

    fun isAppBlocked(packageName: String): Boolean {
        if (!isSelected(packageName)) return false
        return !isFree()
    }

    fun freeMillisRemaining(): Long =
        (store.freeWindowEndsAt - clock()).coerceAtLeast(0)

    fun canPlayNow(): Boolean {
        maybeDailyReset()
        return clock() >= store.retryAvailableAt
    }

    fun retryMillisRemaining(): Long =
        (store.retryAvailableAt - clock()).coerceAtLeast(0)

    fun currentPenaltyMinutes(): Int {
        maybeDailyReset()
        return store.currentPenaltyMinutes
    }

    fun winProbability(): Float = store.winProbabilityPercent / 100f

    fun recordWin(gameType: String) {
        maybeDailyReset()
        store.pendingGame = null
        val before = store.currentPenaltyMinutes
        store.freeWindowEndsAt = clock() + store.freeWindowMinutes * 60_000L
        store.currentPenaltyMinutes = store.basePenaltyMinutes
        store.retryAvailableAt = 0L
        store.lossStreak = 0
        log.insertGameSession(gameType, true, before, store.basePenaltyMinutes)
    }

    fun recordLoss(gameType: String) {
        maybeDailyReset()
        store.pendingGame = null
        val before = store.currentPenaltyMinutes
        val multiplier = store.penaltyMultiplierPercent / 100f
        val next = (before * multiplier).toInt()
            .coerceAtLeast(before + 1)
            .coerceAtMost(store.maxPenaltyMinutes)
        store.currentPenaltyMinutes = next
        store.retryAvailableAt = clock() + next * 60_000L
        store.lossStreak += 1
        log.insertGameSession(gameType, false, before, next)
    }

    /** Marks a hand as dealt; leaving it unfinished is settled as a loss. */
    fun startRound(gameType: String) {
        settleAbandonedRound()
        store.pendingGame = gameType
    }

    fun settleAbandonedRound() {
        store.pendingGame?.let(::recordLoss)
    }

    fun maybeDailyReset() {
        val today = todayEpochDay()
        if (store.lastResetEpochDay != today && isPastResetHour()) {
            store.currentPenaltyMinutes = store.basePenaltyMinutes
            store.retryAvailableAt = 0L
            store.lossStreak = 0
            store.lastResetEpochDay = today
        }
    }

    private fun isPastResetHour(): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = clock() }
        return cal.get(Calendar.HOUR_OF_DAY) >= store.dailyResetHour
    }

    private fun todayEpochDay(): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = clock() }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis / 86_400_000L
    }
}
