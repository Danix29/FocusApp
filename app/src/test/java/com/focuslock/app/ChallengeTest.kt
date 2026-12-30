package com.focuslock.app

import com.focuslock.app.games.MathChallenge
import com.focuslock.app.restrict.RestrictionManager
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class ChallengeTest {

    private val harness = Harness()
    private val challenge = MathChallenge(Random(1))

    private fun solve() = challenge.question.let { it.first * it.second + it.third }

    @Test
    fun `five right answers earn minutes`() {
        repeat(4) { assertEquals(MathChallenge.Result.Correct, challenge.answer(solve())) }

        assertEquals(MathChallenge.Result.Completed(3), challenge.answer(solve()))
        assertEquals(minutes(33), RestrictionManager.balanceMillis())
    }

    @Test
    fun `a wrong answer restarts the streak`() {
        challenge.answer(solve())

        assertEquals(MathChallenge.Result.Wrong, challenge.answer(-1))

        assertEquals(0, challenge.solved)
        assertEquals(0, harness.log.sessions.size)
    }
}
