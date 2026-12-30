package com.focuslock.app.games

import com.focuslock.app.restrict.RestrictionManager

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
        RestrictionManager.settleBet(GAME_TYPE, bet, game.playerWon)
    }

    companion object {
        private const val GAME_TYPE = "blackjack"

        /** @return null if the balance does not cover the bet. */
        fun deal(bet: Int, newGame: () -> BlackjackGame = { BlackjackGame() }): BlackjackRound? {
            if (!RestrictionManager.placeBet(bet)) return null
            return BlackjackRound(newGame(), bet).also { it.settleIfFinished() }
        }
    }
}

/** @return null if the balance does not cover the bet. */
fun QuickGame.playWithBet(bet: Int): GameResult? {
    if (!RestrictionManager.placeBet(bet)) return null
    val result = play(RestrictionManager.winProbability())
    RestrictionManager.settleBet(id, bet, result.won)
    return result
}
