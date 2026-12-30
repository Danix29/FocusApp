package com.focuslock.app.games

import kotlin.random.Random

/** [weight] is how often it lands; [triple] what three of them pay, stake included. */
enum class SlotSymbol(val face: String, val weight: Int, val triple: Double) {
    CHERRY("♥\uFE0E", 7, 5.0),
    LEMON("♣\uFE0E", 5, 6.0),
    BELL("♠\uFE0E", 3, 20.0),
    STAR("BAR", 2, 40.0),
    DIAMOND("♦\uFE0E", 2, 40.0),
    SEVEN("7", 1, 100.0)
}

object SlotMachine {
    private const val TWO_CHERRIES = 2.0
    private val strip = SlotSymbol.values().flatMap { symbol -> List(symbol.weight) { symbol } }

    fun spin(random: Random = Random.Default): List<SlotSymbol> = List(3) { strip.random(random) }

    fun payout(reels: List<SlotSymbol>): Double = when {
        reels.distinct().size == 1 -> reels.first().triple
        reels.count { it == SlotSymbol.CHERRY } == 2 -> TWO_CHERRIES
        else -> 0.0
    }
}
