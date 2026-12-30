package com.focuslock.app

import com.focuslock.app.data.GameSettings
import com.focuslock.app.restrict.RestrictionManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RestrictionManagerTest {

    private val harness = Harness()
    private val store = harness.store

    @Test
    fun `first run grants the daily bank`() {
        assertEquals(minutes(30), RestrictionManager.balanceMillis())
    }

    @Test
    fun `selected app is blocked only with an empty balance`() {
        store.blockedApps = setOf("social")

        assertFalse(RestrictionManager.isAppBlocked("social"))
        RestrictionManager.spend(minutes(31))

        assertTrue(RestrictionManager.isAppBlocked("social"))
        assertFalse(RestrictionManager.isAppBlocked("notes"))
        assertEquals(0L, RestrictionManager.balanceMillis())
    }

    @Test
    fun `stake is taken when the bet is placed`() {
        assertTrue(RestrictionManager.placeBet(5))

        assertEquals(minutes(25), RestrictionManager.balanceMillis())
    }

    @Test
    fun `cannot bet more than the balance or nothing`() {
        assertFalse(RestrictionManager.placeBet(31))
        assertFalse(RestrictionManager.placeBet(0))
        assertFalse(RestrictionManager.placeBet(-5))
        assertEquals(minutes(30), RestrictionManager.balanceMillis())
    }

    @Test
    fun `win returns twice the stake and loss keeps it`() {
        RestrictionManager.placeBet(5)
        RestrictionManager.settleBet("dice", 5, multiplier = 2.0)
        RestrictionManager.placeBet(10)
        RestrictionManager.settleBet("dice", 10, multiplier = 0.0)

        assertEquals(minutes(25), RestrictionManager.balanceMillis())
        assertEquals(listOf(Session("dice", true, 5, 35), Session("dice", false, 10, 25)), harness.log.sessions)
    }

    @Test
    fun `challenge rewards stop at the daily cap`() {
        store.settings = GameSettings(dailyEarnCapMinutes = 5)

        assertEquals(3, RestrictionManager.earn(3))
        assertEquals(2, RestrictionManager.earn(3))
        assertEquals(0, RestrictionManager.earn(3))
        assertEquals(minutes(35), RestrictionManager.balanceMillis())
    }

    @Test
    fun `bank and cap refill at the reset hour without carry over`() {
        RestrictionManager.earn(3)
        RestrictionManager.spend(minutes(20))

        harness.now = harness.at(day = 11, hour = 3)
        assertEquals(minutes(13), RestrictionManager.balanceMillis())
        harness.now = harness.at(day = 11, hour = 4)
        assertEquals(minutes(30), RestrictionManager.balanceMillis())
        assertEquals(15, RestrictionManager.earnRemainingMinutes())
    }

    @Test
    fun `moving the clock back does not refill`() {
        RestrictionManager.spend(minutes(20))

        harness.now = harness.at(day = 9, hour = 12)

        assertEquals(minutes(10), RestrictionManager.balanceMillis())
    }

    @Test
    fun `new settings apply from the next reset`() {
        RestrictionManager.balanceMillis()

        RestrictionManager.updateSettings(GameSettings(dailyBankMinutes = 90))

        assertEquals(30, RestrictionManager.settings().dailyBankMinutes)
        assertEquals(minutes(30), RestrictionManager.balanceMillis())
        harness.now = harness.at(day = 11, hour = 12)
        assertEquals(minutes(90), RestrictionManager.balanceMillis())
        assertEquals(90, RestrictionManager.settings().dailyBankMinutes)
    }
}
