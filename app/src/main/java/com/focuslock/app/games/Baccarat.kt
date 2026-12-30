package com.focuslock.app.games

enum class BaccaratSide(val label: String) { PLAYER("Jugador"), BANKER("Banca"), TIE("Empate") }

data class BaccaratDeal(val player: List<Card>, val banker: List<Card>, val winner: BaccaratSide)

object Baccarat {

    fun total(hand: List<Card>): Int = hand.sumOf { if (it.rank >= 10) 0 else it.rank } % 10

    /** Punto banco: the drawing rules leave no choices to anyone. */
    fun deal(draw: () -> Card): BaccaratDeal {
        val player = mutableListOf(draw())
        val banker = mutableListOf(draw())
        player.add(draw())
        banker.add(draw())

        if (total(player) < 8 && total(banker) < 8) {
            var third: Int? = null
            if (total(player) <= 5) {
                player.add(draw())
                third = total(listOf(player.last()))
            }
            if (bankerDraws(total(banker), third)) banker.add(draw())
        }

        val difference = total(player) - total(banker)
        val winner = when {
            difference > 0 -> BaccaratSide.PLAYER
            difference < 0 -> BaccaratSide.BANKER
            else -> BaccaratSide.TIE
        }
        return BaccaratDeal(player, banker, winner)
    }

    private fun bankerDraws(banker: Int, playerThird: Int?): Boolean {
        if (playerThird == null) return banker <= 5
        return when (banker) {
            0, 1, 2 -> true
            3 -> playerThird != 8
            4 -> playerThird in 2..7
            5 -> playerThird in 4..7
            6 -> playerThird in 6..7
            else -> false
        }
    }

    /** What each staked minute returns. A tie returns player and banker bets. */
    fun payout(bet: BaccaratSide, winner: BaccaratSide): Double = when {
        bet == winner -> when (bet) {
            BaccaratSide.PLAYER -> 2.0
            BaccaratSide.BANKER -> 1.95
            BaccaratSide.TIE -> 9.0
        }
        winner == BaccaratSide.TIE -> 1.0
        else -> 0.0
    }
}
