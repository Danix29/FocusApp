package com.focuslock.app

import com.focuslock.app.games.BlackjackGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlackjackGameTest {

    private fun game(vararg ranks: Int) = BlackjackGame(newShoe = stackedShoe(*ranks))

    @Test
    fun `player natural wins immediately`() {
        val game = game(1, 9, 13, 7)

        assertTrue(game.finished)
        assertTrue(game.playerWon)
    }

    @Test
    fun `two naturals go to the house`() {
        val game = game(1, 1, 13, 12)

        assertTrue(game.finished)
        assertFalse(game.playerWon)
    }

    @Test
    fun `tie goes to the house`() {
        val game = game(10, 10, 8, 8)

        game.stand()

        assertFalse(game.playerWon)
    }

    @Test
    fun `going over 21 loses`() {
        val game = game(10, 10, 6, 7, 13)

        game.hit()

        assertTrue(game.finished)
        assertFalse(game.playerWon)
    }

    @Test
    fun `dealer hits soft 17`() {
        val game = game(10, 1, 9, 6, 4)

        game.stand()

        assertEquals(3, game.dealerHand.size)
        assertEquals(21, game.handValue(game.dealerHand))
    }

    @Test
    fun `dealer stands on hard 17`() {
        val game = game(10, 10, 9, 7)

        game.stand()

        assertEquals(2, game.dealerHand.size)
        assertTrue(game.playerWon)
    }

    @Test
    fun `aces drop to one to avoid busting`() {
        val game = game(1, 10, 1, 7, 9)

        game.hit()

        assertEquals(21, game.handValue(game.playerHand))
    }

    @Test
    fun `second dealer card stays hidden until the hand ends`() {
        val game = game(10, 9, 6, 8)

        assertEquals(listOf(9), game.visibleDealerHand.map { it.rank })
        game.stand()

        assertEquals(game.dealerHand, game.visibleDealerHand)
    }
}
