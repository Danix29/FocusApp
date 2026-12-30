package com.focuslock.app.games

import com.focuslock.app.restrict.RestrictionManager
import kotlin.random.Random

/** Solve [TARGET] operations in a row to earn minutes: effort instead of luck. */
class MathChallenge(private val random: Random = Random.Default) {

    sealed interface Result {
        object Correct : Result
        object Wrong : Result
        data class Completed(val minutes: Int) : Result
    }

    /** a × b + c */
    var question = newQuestion()
        private set
    var solved = 0
        private set

    fun answer(value: Int): Result {
        val (a, b, c) = question
        question = newQuestion()
        if (value != a * b + c) {
            solved = 0
            return Result.Wrong
        }
        solved++
        if (solved < TARGET) return Result.Correct
        solved = 0
        return Result.Completed(RestrictionManager.earn(REWARD_MINUTES))
    }

    private fun newQuestion() =
        Triple(random.nextInt(12, 20), random.nextInt(3, 10), random.nextInt(11, 50))

    companion object {
        const val TARGET = 5
        const val REWARD_MINUTES = 3
    }
}
