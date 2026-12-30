package com.focuslock.app

import com.focuslock.app.games.BlackjackGame
import com.focuslock.app.games.BlackjackRound
import com.focuslock.app.games.CoinFlipGame
import com.focuslock.app.games.playAndRecord
import com.focuslock.app.restrict.RestrictionManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundTest {

    private val harness = Harness()
    private val log = harness.log

    private fun round(vararg ranks: Int) = BlackjackRound(BlackjackGame(newShoe = stackedShoe(*ranks)))

    @Test
    fun `quick game result is recorded as soon as it is played`() {
        harness.store.winProbabilityPercent = 0

        CoinFlipGame.playAndRecord()

        assertEquals(listOf(Session("coin_flip", false, 5, 9)), log.sessions)
        assertFalse(RestrictionManager.canPlayNow())
    }

    @Test
    fun `losing blackjack hand is recorded without further input`() {
        val round = round(10, 10, 6, 7, 13)

        round.hit()

        assertEquals(listOf(Session("blackjack", false, 5, 9)), log.sessions)
    }

    @Test
    fun `natural is recorded on deal`() {
        round(1, 9, 13, 7)

        assertEquals(listOf(Session("blackjack", true, 5, 5)), log.sessions)
    }

    @Test
    fun `finished hand is recorded only once`() {
        val round = round(10, 10, 9, 7)

        round.stand()
        round.stand()
        round.hit()
        RestrictionManager.settleAbandonedRound()

        assertEquals(1, log.sessions.size)
    }

    @Test
    fun `abandoned hand counts as a loss`() {
        round(10, 10, 6, 7)

        RestrictionManager.settleAbandonedRound()

        assertEquals(listOf(Session("blackjack", false, 5, 9)), log.sessions)
        assertFalse(RestrictionManager.canPlayNow())
    }

    @Test
    fun `dealing again settles the previous unfinished hand`() {
        round(10, 10, 6, 7)

        round(10, 10, 6, 7)

        assertEquals(1, log.sessions.size)
    }

    @Test
    fun `nothing is settled when no hand is open`() {
        RestrictionManager.settleAbandonedRound()

        assertTrue(log.sessions.isEmpty())
    }
}
