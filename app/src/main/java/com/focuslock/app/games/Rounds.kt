package com.focuslock.app.games

import com.focuslock.app.restrict.RestrictionManager
import kotlin.random.Random

/** A blackjack hand with a stake, paid the moment it is decided. */
class BlackjackRound private constructor(val game: BlackjackGame, val bet: Int) {

    private var settled = false

    fun hit() {
        game.hit()
        settleIfFinished()
    }

    fun stand() {
        game.stand()
        settleIfFinished()
    }

    private fun settleIfFinished() {
        if (settled || !game.finished) return
        settled = true
        RestrictionManager.settleBet("blackjack", bet, if (game.playerWon) 2.0 else 0.0)
    }

    companion object {
        /** @return null if the balance does not cover the bet. */
        fun deal(bet: Int, newGame: () -> BlackjackGame = { BlackjackGame() }): BlackjackRound? {
            if (!RestrictionManager.placeBet(bet)) return null
            return BlackjackRound(newGame(), bet).also { it.settleIfFinished() }
        }
    }
}

/** A video poker hand: the stake is taken on the deal and paid on the draw. */
class PokerRound private constructor(val game: VideoPokerGame, val bet: Int) {

    fun draw(held: Set<Int>) {
        if (game.result != null) return
        game.draw(held)
        RestrictionManager.settleBet("poker", bet, game.result!!.pays.toDouble())
    }

    companion object {
        fun deal(bet: Int, newGame: () -> VideoPokerGame = { VideoPokerGame() }): PokerRound? {
            if (!RestrictionManager.placeBet(bet)) return null
            return PokerRound(newGame(), bet)
        }
    }
}

/** @return null if the balance does not cover the bet. */
fun QuickGame.playWithBet(bet: Int, choice: Int): GameResult? {
    if (!RestrictionManager.placeBet(bet)) return null
    val result = play(choice, RestrictionManager.winProbability())
    RestrictionManager.settleBet(id, bet, if (result.won) 2.0 else 0.0)
    return result
}

data class RouletteSpin(val number: Int, val multiplier: Int)

fun playRoulette(stake: Int, bet: RouletteBet, pick: () -> Int = { Random.nextInt(37) }): RouletteSpin? {
    if (!RestrictionManager.placeBet(stake)) return null
    val number = pick()
    val multiplier = if (bet.covers(number)) bet.multiplier else 0
    RestrictionManager.settleBet("ruleta", stake, multiplier.toDouble())
    return RouletteSpin(number, multiplier)
}

data class SlotSpin(val reels: List<SlotSymbol>, val multiplier: Double)

fun playSlots(stake: Int, random: Random = Random.Default): SlotSpin? {
    if (!RestrictionManager.placeBet(stake)) return null
    val reels = SlotMachine.spin(random)
    val multiplier = SlotMachine.payout(reels)
    RestrictionManager.settleBet("tragaperras", stake, multiplier)
    return SlotSpin(reels, multiplier)
}

data class BaccaratResult(val deal: BaccaratDeal, val multiplier: Double)

fun playBaccarat(
    stake: Int,
    side: BaccaratSide,
    draw: () -> Card = singleDeck().shuffled().iterator()::next
): BaccaratResult? {
    if (!RestrictionManager.placeBet(stake)) return null
    val deal = Baccarat.deal(draw)
    val multiplier = Baccarat.payout(side, deal.winner)
    RestrictionManager.settleBet("bacará", stake, multiplier)
    return BaccaratResult(deal, multiplier)
}
