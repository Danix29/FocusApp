package com.focuslock.app.games

import kotlin.random.Random

/** Jacks or Better. [pays] is what each staked minute returns. */
enum class PokerHand(val label: String, val pays: Int) {
    ROYAL_FLUSH("Escalera real", 250),
    STRAIGHT_FLUSH("Escalera de color", 50),
    FOUR_OF_A_KIND("Póker", 25),
    FULL_HOUSE("Full", 9),
    FLUSH("Color", 6),
    STRAIGHT("Escalera", 4),
    THREE_OF_A_KIND("Trío", 3),
    TWO_PAIR("Doble pareja", 2),
    JACKS_OR_BETTER("Pareja de J o mejor", 1),
    NOTHING("Sin premio", 0);

    companion object {
        private val BROADWAY = listOf(1, 10, 11, 12, 13)

        fun of(hand: List<Card>): PokerHand {
            val ranks = hand.map { it.rank }.sorted()
            val groups = ranks.groupBy { it }.mapValues { it.value.size }
            val sizes = groups.values.sortedDescending()
            val flush = hand.map { it.suit }.distinct().size == 1
            val straight = groups.size == 5 && (ranks.last() - ranks.first() == 4 || ranks == BROADWAY)
            return when {
                flush && ranks == BROADWAY -> ROYAL_FLUSH
                flush && straight -> STRAIGHT_FLUSH
                sizes[0] == 4 -> FOUR_OF_A_KIND
                sizes == listOf(3, 2) -> FULL_HOUSE
                flush -> FLUSH
                straight -> STRAIGHT
                sizes[0] == 3 -> THREE_OF_A_KIND
                sizes == listOf(2, 2, 1) -> TWO_PAIR
                groups.any { (rank, count) -> count == 2 && (rank == 1 || rank >= 11) } -> JACKS_OR_BETTER
                else -> NOTHING
            }
        }
    }
}

/** One deal and one draw from a single deck. */
class VideoPokerGame(
    random: Random = Random.Default,
    newDeck: () -> List<Card> = { singleDeck().shuffled(random) }
) {
    private val deck = ArrayDeque(newDeck())
    val hand: MutableList<Card> = MutableList(5) { deck.removeFirst() }

    var result: PokerHand? = null
        private set

    fun draw(held: Set<Int>) {
        if (result != null) return
        hand.indices.filterNot { it in held }.forEach { hand[it] = deck.removeFirst() }
        result = PokerHand.of(hand)
    }
}

fun singleDeck(): List<Card> =
    listOf("♠", "♥", "♦", "♣").flatMap { suit -> (1..13).map { rank -> Card(rank, suit) } }
