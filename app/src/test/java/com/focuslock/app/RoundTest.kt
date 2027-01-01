package com.focuslock.app

import com.focuslock.app.data.GameSettings
import com.focuslock.app.games.BlackjackGame
import com.focuslock.app.games.BlackjackRound
import com.focuslock.app.games.CoinFlipGame
import com.focuslock.app.games.playWithBet
import com.focuslock.app.restrict.RestrictionManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RoundTest {

    private val harness = Harness()
    private val log = harness.log

    private fun round(bet: Int, vararg ranks: Int) =
        BlackjackRound.deal(bet) { BlackjackGame(newShoe = stackedShoe(*ranks)) }

    private fun balance() = RestrictionManager.balanceMillis()

    @Test
    fun `quick game pays according to the result`() {
        harness.store.settings = GameSettings(winProbabilityPercent = 0)

        assertNotNull(CoinFlipGame.playWithBet(5, CoinFlipGame.HEADS))

        assertEquals(minutes(25), balance())
    }

    @Test
    fun `quick game is refused without enough balance`() {
        assertNull(CoinFlipGame.playWithBet(31, CoinFlipGame.HEADS))
        assertEquals(0, log.sessions.size)
    }

    @Test
    fun `leaving a hand loses the stake`() {
        round(10, 10, 10, 6, 7)

        assertEquals(minutes(20), balance())
    }

    @Test
    fun `losing hand is settled once`() {
        val round = round(5, 10, 10, 6, 7, 13)!!

        round.hit()
        round.hit()
        round.stand()

        assertEquals(listOf(Session("blackjack", false, 5, 25)), log.sessions)
    }

    @Test
    fun `natural is paid on deal`() {
        round(5, 1, 9, 13, 7)

        assertEquals(minutes(35), balance())
    }

    @Test
    fun `hand is not dealt without enough balance`() {
        assertNull(round(31, 10, 10, 6, 7))
    }
}
