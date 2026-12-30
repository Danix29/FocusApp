package com.focuslock.app

import com.focuslock.app.games.Baccarat
import com.focuslock.app.games.BaccaratSide
import com.focuslock.app.games.Card
import com.focuslock.app.games.MemoryGame
import com.focuslock.app.games.PokerHand
import com.focuslock.app.games.PokerRound
import com.focuslock.app.games.RouletteBet
import com.focuslock.app.games.SlotMachine
import com.focuslock.app.games.SlotSymbol
import com.focuslock.app.games.VideoPokerGame
import com.focuslock.app.games.playBaccarat
import com.focuslock.app.games.playRoulette
import com.focuslock.app.games.playSlots
import com.focuslock.app.restrict.RestrictionManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MoreGamesTest {

    private fun cards(vararg specs: String): List<Card> = specs.map { spec ->
        val rank = when (val label = spec.dropLast(1)) {
            "A" -> 1; "J" -> 11; "Q" -> 12; "K" -> 13
            else -> label.toInt()
        }
        Card(rank, spec.takeLast(1))
    }

    @Test
    fun `roulette pays by coverage and zero beats every outside bet`() {
        val outside = listOf(RouletteBet.Red, RouletteBet.Black, RouletteBet.Even, RouletteBet.Odd,
            RouletteBet.Low, RouletteBet.High, RouletteBet.Dozen(1))
        assertTrue(outside.none { it.covers(0) })
        assertEquals(18, (0..36).count { RouletteBet.Red.covers(it) })
        assertEquals(18, (0..36).count { RouletteBet.Black.covers(it) })
        assertEquals(12, (0..36).count { RouletteBet.Dozen(2).covers(it) })
        assertTrue(RouletteBet.Number(0).covers(0))
        // Every bet returns 36/37 on average: the single zero is the whole house edge.
        (outside + RouletteBet.Number(7)).forEach { bet ->
            assertEquals(36, (0..36).count { bet.covers(it) } * bet.multiplier)
        }
    }

    @Test
    fun `a winning number bet is paid into the wallet`() {
        Harness()
        val spin = playRoulette(2, RouletteBet.Number(17)) { 17 }!!

        assertEquals(36, spin.multiplier)
        assertEquals(minutes(28 + 72), RestrictionManager.balanceMillis())
    }

    @Test
    fun `winnings cannot push the balance past four daily banks`() {
        Harness()
        playRoulette(30, RouletteBet.Number(5)) { 5 }

        assertEquals(minutes(120), RestrictionManager.balanceMillis())
    }

    @Test
    fun `no game starts without enough balance`() {
        Harness()
        assertNull(playRoulette(31, RouletteBet.Red) { 1 })
        assertNull(playSlots(31))
        assertNull(playBaccarat(31, BaccaratSide.PLAYER))
        assertNull(PokerRound.deal(31))
    }

    @Test
    fun `slots keep a small house edge`() {
        val symbols = SlotSymbol.values().flatMap { symbol -> List(symbol.weight) { symbol } }
        var returned = 0.0
        for (a in symbols) for (b in symbols) for (c in symbols) returned += SlotMachine.payout(listOf(a, b, c))
        val rtp = returned / (symbols.size * symbols.size * symbols.size)

        assertTrue("rtp $rtp", rtp in 0.90..0.97)
        assertEquals(100.0, SlotMachine.payout(List(3) { SlotSymbol.SEVEN }), 0.0)
        assertEquals(0.0, SlotMachine.payout(listOf(SlotSymbol.SEVEN, SlotSymbol.STAR, SlotSymbol.BELL)), 0.0)
    }

    @Test
    fun `poker hands are ranked`() {
        fun rank(vararg specs: String) = PokerHand.of(cards(*specs))

        assertEquals(PokerHand.ROYAL_FLUSH, rank("10♠", "J♠", "Q♠", "K♠", "A♠"))
        assertEquals(PokerHand.STRAIGHT_FLUSH, rank("A♥", "2♥", "3♥", "4♥", "5♥"))
        assertEquals(PokerHand.FOUR_OF_A_KIND, rank("9♠", "9♥", "9♦", "9♣", "2♠"))
        assertEquals(PokerHand.FULL_HOUSE, rank("9♠", "9♥", "9♦", "2♣", "2♠"))
        assertEquals(PokerHand.FLUSH, rank("2♠", "5♠", "9♠", "J♠", "K♠"))
        assertEquals(PokerHand.STRAIGHT, rank("10♠", "J♥", "Q♠", "K♠", "A♠"))
        assertEquals(PokerHand.THREE_OF_A_KIND, rank("9♠", "9♥", "9♦", "3♣", "2♠"))
        assertEquals(PokerHand.TWO_PAIR, rank("9♠", "9♥", "3♦", "3♣", "2♠"))
        assertEquals(PokerHand.JACKS_OR_BETTER, rank("J♠", "J♥", "3♦", "4♣", "2♠"))
        assertEquals(PokerHand.NOTHING, rank("10♠", "10♥", "3♦", "4♣", "2♠"))
        assertEquals(PokerHand.NOTHING, rank("Q♠", "K♥", "A♦", "2♣", "3♠"))
    }

    @Test
    fun `poker replaces only the cards not held and pays once`() {
        val harness = Harness()
        val deck = cards("J♠", "J♥", "3♦", "4♣", "7♠", "J♦", "8♥", "9♣")
        val round = PokerRound.deal(5) { VideoPokerGame(newDeck = { deck }) }!!
        assertEquals(minutes(25), RestrictionManager.balanceMillis())

        round.draw(held = setOf(0, 1))
        round.draw(held = emptySet())

        assertEquals(cards("J♠", "J♥", "J♦", "8♥", "9♣"), round.game.hand)
        assertEquals(PokerHand.THREE_OF_A_KIND, round.game.result)
        assertEquals(minutes(40), RestrictionManager.balanceMillis())
        assertEquals(1, harness.log.sessions.size)
    }

    private fun shoe(vararg ranks: Int): () -> Card {
        val queue = ArrayDeque(ranks.map { Card(it, "♠") })
        return { queue.removeFirst() }
    }

    @Test
    fun `baccarat stops on a natural`() {
        // player, banker, player, banker
        val deal = Baccarat.deal(shoe(4, 13, 5, 7))

        assertEquals(2, deal.player.size)
        assertEquals(2, deal.banker.size)
        assertEquals(BaccaratSide.PLAYER, deal.winner)
    }

    @Test
    fun `baccarat third card rules`() {
        // Player draws on 5; banker on 3 does not draw against a player third card of 8.
        val deal = Baccarat.deal(shoe(2, 1, 3, 2, 8))

        assertEquals(3, deal.player.size)
        assertEquals(2, deal.banker.size)
        assertEquals(3, Baccarat.total(deal.player))
        assertEquals(BaccaratSide.TIE, deal.winner)
    }

    @Test
    fun `baccarat payouts`() {
        assertEquals(2.0, Baccarat.payout(BaccaratSide.PLAYER, BaccaratSide.PLAYER), 0.0)
        assertEquals(1.95, Baccarat.payout(BaccaratSide.BANKER, BaccaratSide.BANKER), 0.0)
        assertEquals(9.0, Baccarat.payout(BaccaratSide.TIE, BaccaratSide.TIE), 0.0)
        assertEquals(1.0, Baccarat.payout(BaccaratSide.BANKER, BaccaratSide.TIE), 0.0)
        assertEquals(0.0, Baccarat.payout(BaccaratSide.TIE, BaccaratSide.PLAYER), 0.0)
    }

    private fun pairsOf(game: MemoryGame) = game.faces.indices.groupBy { game.faces[it] }.values

    @Test
    fun `solving the memory board in few moves earns minutes`() {
        Harness()
        val game = MemoryGame(Random(1))
        var last: MemoryGame.Flip = MemoryGame.Flip.Ignored
        pairsOf(game).forEach { (a, b) -> game.flip(a); last = game.flip(b) }

        assertEquals(MemoryGame.Flip.Completed(3), last)
        assertEquals(minutes(33), RestrictionManager.balanceMillis())
    }

    @Test
    fun `too many moves earn nothing and repeated taps are ignored`() {
        Harness()
        val game = MemoryGame(Random(1))
        val pairs = pairsOf(game).toList()
        game.flip(pairs[0][0])
        assertEquals(MemoryGame.Flip.Ignored, game.flip(pairs[0][0]))
        assertEquals(MemoryGame.Flip.Miss, game.flip(pairs[1][0]))
        repeat(MemoryGame.MAX_MOVES) { game.flip(pairs[0][0]); game.flip(pairs[1][0]) }

        var last: MemoryGame.Flip = MemoryGame.Flip.Ignored
        pairs.forEach { (a, b) -> game.flip(a); last = game.flip(b) }

        assertEquals(MemoryGame.Flip.Completed(0), last)
        assertEquals(minutes(30), RestrictionManager.balanceMillis())
    }
}
