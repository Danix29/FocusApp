package com.focuslock.app

import com.focuslock.app.restrict.RestrictionManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RestrictionManagerTest {

    private val harness = Harness()
    private val store = harness.store

    @Test
    fun `blocked app stays blocked until a game is won`() {
        store.blockedApps = setOf("app.social")

        assertTrue(RestrictionManager.isAppBlocked("app.social"))
        assertFalse(RestrictionManager.isAppBlocked("app.other"))

        RestrictionManager.recordWin("dice")
        assertFalse(RestrictionManager.isAppBlocked("app.social"))
    }

    @Test
    fun `free window expires after the configured minutes`() {
        store.blockedApps = setOf("app.social")
        RestrictionManager.recordWin("dice")

        harness.advanceMinutes(9)
        assertFalse(RestrictionManager.isAppBlocked("app.social"))
        harness.advanceMinutes(1)
        assertTrue(RestrictionManager.isAppBlocked("app.social"))
    }

    @Test
    fun `loss multiplies the penalty and starts a cooldown`() {
        RestrictionManager.recordLoss("dice")

        assertEquals(9, store.currentPenaltyMinutes)
        assertFalse(RestrictionManager.canPlayNow())
        harness.advanceMinutes(9)
        assertTrue(RestrictionManager.canPlayNow())
        assertEquals(listOf(Session("dice", false, 5, 9)), harness.log.sessions)
    }

    @Test
    fun `penalty always grows by at least one minute`() {
        store.penaltyMultiplierPercent = 101

        RestrictionManager.recordLoss("dice")

        assertEquals(6, store.currentPenaltyMinutes)
    }

    @Test
    fun `penalty never exceeds the maximum`() {
        store.maxPenaltyMinutes = 7

        RestrictionManager.recordLoss("dice")

        assertEquals(7, store.currentPenaltyMinutes)
    }

    @Test
    fun `daily reset restores the base penalty after the reset hour`() {
        RestrictionManager.recordLoss("dice")

        harness.now = harness.at(day = 11, hour = 3)
        assertEquals(9, RestrictionManager.currentPenaltyMinutes())
        harness.now = harness.at(day = 11, hour = 4)
        assertEquals(5, RestrictionManager.currentPenaltyMinutes())
    }
}
