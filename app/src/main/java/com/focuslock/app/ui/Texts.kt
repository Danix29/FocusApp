package com.focuslock.app.ui

import java.util.Calendar

/** Time left until the wallet refills at [resetHour]. */
fun millisUntilReset(now: Long, resetHour: Int): Long {
    val reset = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, resetHour)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
    }
    return reset.timeInMillis - now
}

fun formatWait(millis: Long): String {
    val minutes = (millis + 59_999) / 60_000
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0L -> "$rest min"
        rest == 0L -> "$hours h"
        else -> "$hours h $rest min"
    }
}

private val GAME_NAMES = mapOf(
    "blackjack" to "Blackjack", "coin_flip" to "Cara o cruz", "dice" to "Alto o bajo", "poker" to "Póker",
    "ruleta" to "Ruleta", "tragaperras" to "Tragaperras", "bacará" to "Bacará", "memoria" to "Memoria",
    "reto" to "Reto", "online" to "Con amigos"
)

/** A push is stored as not won, so the text only says whether it paid out. */
fun historyLine(gameType: String, won: Boolean, betMinutes: Int): String {
    val detail = when {
        gameType == "online" -> "Movimiento de una apuesta"
        betMinutes == 0 -> "Minutos ganados"
        won -> "Ganada, apostaste $betMinutes min"
        else -> "Sin premio, apostaste $betMinutes min"
    }
    return "${GAME_NAMES[gameType] ?: gameType}\n$detail"
}
