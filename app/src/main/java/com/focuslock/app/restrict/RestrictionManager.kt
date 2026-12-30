package com.focuslock.app.restrict

import com.focuslock.app.data.GameSettings
import com.focuslock.app.data.Prefs
import com.focuslock.app.data.RestrictionStore
import com.focuslock.app.data.SessionLog
import java.util.Calendar

/** The daily time wallet: what can be spent, bet and earned. */
object RestrictionManager {

    const val MINUTE_MS = 60_000L
    private const val MAX_BANKS = 4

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

    fun now(): Long = clock()

    fun balanceMillis(): Long {
        maybeDailyReset()
        return store.balanceMillis
    }

    /** Whole minutes available to bet. */
    fun balanceMinutes(): Int = (balanceMillis() / MINUTE_MS).toInt()

    fun settings(): GameSettings {
        maybeDailyReset()
        return store.settings
    }

    fun pendingSettings(): GameSettings? {
        maybeDailyReset()
        return store.pendingSettings
    }

    /** Takes effect at the next reset, so it cannot be used to escape today's limit. */
    fun updateSettings(settings: GameSettings) {
        maybeDailyReset()
        store.pendingSettings = settings.takeUnless { it == store.settings }
    }

    fun isSelected(packageName: String): Boolean = store.blockedApps.contains(packageName)

    fun isAppBlocked(packageName: String): Boolean = isSelected(packageName) && balanceMillis() <= 0

    fun spend(millis: Long) {
        store.balanceMillis = (balanceMillis() - millis).coerceAtLeast(0)
    }

    /** Takes the stake up front, so abandoning a round loses it. */
    fun placeBet(minutes: Int): Boolean {
        if (minutes < 1 || minutes > balanceMinutes()) return false
        store.balanceMillis -= minutes * MINUTE_MS
        return true
    }

    /** [multiplier] is what each staked minute returns: 0 loses, 1 is a push. */
    fun settleBet(gameType: String, minutes: Int, multiplier: Double) {
        if (multiplier > 0) credit((minutes * multiplier * MINUTE_MS).toLong())
        log.insertGameSession(gameType, multiplier > 1, minutes, balanceMinutes())
    }

    /** A stake (negative) or a payout (positive) decided on the server. */
    fun applyOnline(minutes: Int) {
        if (minutes < 0) return spend(-minutes * MINUTE_MS)
        credit(minutes * MINUTE_MS)
        log.insertGameSession("online", true, 0, balanceMinutes())
    }

    /** Jackpots must not undo the limit; a balance already above the cap is kept. */
    private fun credit(millis: Long) {
        val balance = balanceMillis()
        val cap = store.settings.dailyBankMinutes * MAX_BANKS * MINUTE_MS
        store.balanceMillis = (balance + millis).coerceAtMost(maxOf(cap, balance))
    }

    fun earnRemainingMinutes(): Int {
        maybeDailyReset()
        return (store.settings.dailyEarnCapMinutes - store.earnedTodayMinutes).coerceAtLeast(0)
    }

    /** @return the minutes actually granted, limited by the daily cap. */
    fun earn(minutes: Int): Int {
        val granted = minutes.coerceIn(0, earnRemainingMinutes())
        if (granted > 0) {
            store.earnedTodayMinutes += granted
            store.balanceMillis += granted * MINUTE_MS
            log.insertGameSession("reto", true, 0, balanceMinutes())
        }
        return granted
    }

    fun winProbability(): Float = settings().winProbabilityPercent / 100f

    private fun maybeDailyReset() {
        // Only move forward: turning the clock back must not refill the wallet.
        if (dayKey(store.settings.dailyResetHour) <= store.lastResetDay) return
        store.pendingSettings?.let {
            store.settings = it
            store.pendingSettings = null
        }
        store.lastResetDay = dayKey(store.settings.dailyResetHour)
        store.balanceMillis = store.settings.dailyBankMinutes * MINUTE_MS
        store.earnedTodayMinutes = 0
    }

    /** A day starts at the reset hour, not at midnight. */
    private fun dayKey(resetHour: Int): Int {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = clock()
            add(Calendar.HOUR_OF_DAY, -resetHour)
        }
        return calendar.get(Calendar.YEAR) * 1000 + calendar.get(Calendar.DAY_OF_YEAR)
    }
}
