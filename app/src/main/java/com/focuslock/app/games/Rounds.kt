package com.focuslock.app.games

import com.focuslock.app.restrict.RestrictionManager

/**
 * A blackjack hand whose result is recorded the moment it is decided, so
 * leaving the screen cannot undo it.
 */
class BlackjackRound(val game: BlackjackGame) {

    private var recorded = false

    init {
        RestrictionManager.startRound(GAME_TYPE)
        recordIfFinished()
    }

    fun hit() {
        game.hit()
        recordIfFinished()
    }

    fun stand() {
        game.stand()
        recordIfFinished()
    }

    private fun recordIfFinished() {
        if (recorded || !game.finished) return
        recorded = true
        if (game.playerWon) {
            RestrictionManager.recordWin(GAME_TYPE)
        } else {
            RestrictionManager.recordLoss(GAME_TYPE)
        }
    }

    private companion object {
        const val GAME_TYPE = "blackjack"
    }
}

fun QuickGame.playAndRecord(): GameResult {
    val result = play(RestrictionManager.winProbability())
    if (result.won) RestrictionManager.recordWin(id) else RestrictionManager.recordLoss(id)
    return result
}
