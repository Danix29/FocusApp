package com.focuslock.app

import com.focuslock.app.games.CoinFlipGame
import com.focuslock.app.games.DiceGame
import com.focuslock.app.ui.CardChange
import com.focuslock.app.ui.cardChanges
import com.focuslock.app.ui.mayPlayMusic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CasinoUiTest {

    @Test
    fun `new cards are dealt and existing ones stay`() {
        assertEquals(listOf(CardChange.Deal(0), CardChange.Deal(1)), cardChanges(emptyList(), listOf("A♠", "K♠")))
        assertEquals(listOf(CardChange.Deal(2)), cardChanges(listOf("A♠", "K♠"), listOf("A♠", "K♠", "2♥")))
    }

    @Test
    fun `revealing the hidden card flips it before dealing more`() {
        val changes = cardChanges(listOf("9♠", null), listOf("9♠", "7♦", "3♣"))

        assertEquals(listOf(CardChange.Flip(1), CardChange.Deal(2)), changes)
    }

    @Test
    fun `music respects mute, silent mode and other audio`() {
        assertTrue(mayPlayMusic(muted = false, ringerNormal = true, otherAudioPlaying = false))
        assertFalse(mayPlayMusic(muted = true, ringerNormal = true, otherAudioPlaying = false))
        assertFalse(mayPlayMusic(muted = false, ringerNormal = false, otherAudioPlaying = false))
        assertFalse(mayPlayMusic(muted = false, ringerNormal = true, otherAudioPlaying = true))
    }

    @Test
    fun `the coin falls on the player's side only when they win`() {
        listOf(CoinFlipGame.HEADS, CoinFlipGame.TAILS).forEach { choice ->
            assertEquals(choice, CoinFlipGame.play(choice, 1f, Random(1)).face)
            assertTrue(CoinFlipGame.play(choice, 0f, Random(1)).face != choice)
        }
    }

    @Test
    fun `the die lands in the chosen half only when the player wins`() {
        repeat(50) { seed ->
            assertTrue(DiceGame.play(DiceGame.HIGH, 1f, Random(seed)).face in 4..6)
            assertTrue(DiceGame.play(DiceGame.LOW, 1f, Random(seed)).face in 1..3)
            assertTrue(DiceGame.play(DiceGame.HIGH, 0f, Random(seed)).face in 1..3)
            assertTrue(DiceGame.play(DiceGame.LOW, 0f, Random(seed)).face in 4..6)
        }
    }

    @Test
    fun `the face shown matches the outcome text`() {
        repeat(50) { seed ->
            val die = DiceGame.play(DiceGame.HIGH, 0.5f, Random(seed))
            val coin = CoinFlipGame.play(CoinFlipGame.TAILS, 0.5f, Random(seed))

            assertTrue(die.detail.endsWith("salió ${die.face}"))
            assertTrue(coin.detail.endsWith(if (coin.face == CoinFlipGame.HEADS) "cara" else "cruz"))
        }
    }
}
