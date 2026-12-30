package com.focuslock.app

import com.focuslock.app.data.GameSettings
import com.focuslock.app.data.RestrictionStore
import com.focuslock.app.data.SessionLog
import com.focuslock.app.games.Card
import com.focuslock.app.restrict.RestrictionManager
import java.util.Calendar

class FakeStore : RestrictionStore {
    override var settings = GameSettings()
    override var pendingSettings: GameSettings? = null
    override var balanceMillis = 0L
    override var earnedTodayMinutes = 0
    override var lastResetDay = 0
    override var blockedApps = emptySet<String>()
}

data class Session(val gameType: String, val won: Boolean, val bet: Int, val balanceAfter: Int)

class FakeLog : SessionLog {
    val sessions = mutableListOf<Session>()
    override fun insertGameSession(gameType: String, won: Boolean, betMin: Int, balanceAfterMin: Int) {
        sessions.add(Session(gameType, won, betMin, balanceAfterMin))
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

    fun advanceSeconds(seconds: Int) {
        now += seconds * 1_000L
    }

    fun at(day: Int, hour: Int): Long = Calendar.getInstance().apply {
        clear()
        set(2027, Calendar.JANUARY, day, hour, 0)
    }.timeInMillis
}

fun minutes(value: Int): Long = value * 60_000L

/** Cards are dealt player, dealer, player, dealer, then in order. */
fun stackedShoe(vararg ranks: Int): () -> List<Card> = { ranks.map { Card(it, "♠") } }
