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
    fun `the face shown matches the outcome text`() {
        repeat(50) { seed ->
            val die = DiceGame.play(0.5f, Random(seed))
            val coin = CoinFlipGame.play(0.5f, Random(seed))

            assertTrue(die.detail.endsWith("salió ${die.face}"))
            assertTrue(coin.detail.endsWith(if (coin.face == CoinFlipGame.HEADS) "cara" else "cruz"))
        }
    }
}
