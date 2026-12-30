package com.focuslock.app.games

import com.focuslock.app.restrict.RestrictionManager
import kotlin.random.Random

/** Find every pair within [MAX_MOVES] to earn minutes. */
class MemoryGame(random: Random = Random.Default) {

    sealed interface Flip {
        object First : Flip
        object Match : Flip
        object Miss : Flip
        object Ignored : Flip
        data class Completed(val minutes: Int) : Flip
    }

    val faces: List<String> = FACES.flatMap { listOf(it, it) }.shuffled(random)
    val matched = mutableSetOf<Int>()
    var moves = 0
        private set
    private var first: Int? = null

    fun flip(index: Int): Flip {
        if (index in matched || index == first) return Flip.Ignored
        val previous = first
        if (previous == null) {
            first = index
            return Flip.First
        }
        first = null
        moves++
        if (faces[previous] != faces[index]) return Flip.Miss
        matched += previous
        matched += index
        if (matched.size < faces.size) return Flip.Match
        return Flip.Completed(if (moves <= MAX_MOVES) RestrictionManager.earn(REWARD_MINUTES) else 0)
    }

    companion object {
        const val MAX_MOVES = 10
        const val REWARD_MINUTES = 3
        private val FACES = listOf("♠", "♥", "♦", "♣", "★", "●")
    }
}
