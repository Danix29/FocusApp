package com.focuslock.app

import com.focuslock.app.data.RestrictionStore
import com.focuslock.app.data.SessionLog
import com.focuslock.app.games.Card
import com.focuslock.app.restrict.RestrictionManager
import java.util.Calendar

class FakeStore : RestrictionStore {
    override var winProbabilityPercent = 45
    override var freeWindowMinutes = 10
    override var penaltyMultiplierPercent = 180
    override var basePenaltyMinutes = 5
    override var maxPenaltyMinutes = 120
    override var dailyResetHour = 4
    override var currentPenaltyMinutes = 5
    override var freeWindowEndsAt = 0L
    override var retryAvailableAt = 0L
    override var lastResetEpochDay = -1L
    override var lossStreak = 0
    override var blockedApps = emptySet<String>()
    override var pendingGame: String? = null
}

data class Session(val gameType: String, val won: Boolean, val before: Int, val after: Int)

class FakeLog : SessionLog {
    val sessions = mutableListOf<Session>()
    override fun insertGameSession(gameType: String, won: Boolean, penaltyBeforeMin: Int, penaltyAfterMin: Int) {
        sessions.add(Session(gameType, won, penaltyBeforeMin, penaltyAfterMin))
    }
}

/** Wires RestrictionManager to in-memory fakes with a controllable clock. */
class Harness(hour: Int = 12) {
    val store = FakeStore()
    val log = FakeLog()
    var now: Long = at(day = 10, hour = hour)

    init {
        RestrictionManager.init(log, store) { now }
    }

    fun advanceMinutes(minutes: Int) {
        now += minutes * 60_000L
    }

    fun at(day: Int, hour: Int): Long = Calendar.getInstance().apply {
        clear()
        set(2027, Calendar.JANUARY, day, hour, 0)
    }.timeInMillis
}

/** Cards are dealt player, dealer, player, dealer, then in order. */
fun stackedShoe(vararg ranks: Int): () -> List<Card> = { ranks.map { Card(it, "♠") } }
