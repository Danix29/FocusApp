package com.focuslock.app.games

/** European single-zero roulette. [multiplier] includes the returned stake. */
sealed class RouletteBet(val multiplier: Int, val label: String) {
    abstract fun covers(number: Int): Boolean

    object Red : RouletteBet(2, "Rojo") {
        override fun covers(number: Int) = number in Roulette.RED_NUMBERS
    }
    object Black : RouletteBet(2, "Negro") {
        override fun covers(number: Int) = number != 0 && number !in Roulette.RED_NUMBERS
    }
    object Even : RouletteBet(2, "Par") {
        override fun covers(number: Int) = number != 0 && number % 2 == 0
    }
    object Odd : RouletteBet(2, "Impar") {
        override fun covers(number: Int) = number % 2 == 1
    }
    object Low : RouletteBet(2, "1-18") {
        override fun covers(number: Int) = number in 1..18
    }
    object High : RouletteBet(2, "19-36") {
        override fun covers(number: Int) = number in 19..36
    }
    class Dozen(private val index: Int) : RouletteBet(3, "Docena $index") {
        override fun covers(number: Int) = number in (index - 1) * 12 + 1..index * 12
    }
    class Number(private val chosen: Int) : RouletteBet(36, "Número $chosen") {
        override fun covers(number: Int) = number == chosen
    }
}

object Roulette {
    val RED_NUMBERS = setOf(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36)

    /** Pocket order around a European wheel. */
    val WHEEL = listOf(
        0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10,
        5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26
    )
}
