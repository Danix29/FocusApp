package com.focuslock.app

import com.focuslock.app.ui.formatWait
import com.focuslock.app.ui.historyLine
import com.focuslock.app.ui.millisUntilReset
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class LockScreenTest {

    private fun at(hour: Int, minute: Int) = Calendar.getInstance().apply {
        set(2027, Calendar.MARCH, 10, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun `the wait runs to today's reset when it is still ahead`() {
        assertEquals(minutes(90), millisUntilReset(at(2, 30), resetHour = 4))
    }

    @Test
    fun `after the reset hour the wait runs to tomorrow`() {
        assertEquals(minutes(23 * 60), millisUntilReset(at(5, 0), resetHour = 4))
        assertEquals(minutes(24 * 60), millisUntilReset(at(4, 0), resetHour = 4))
    }

    @Test
    fun `waits read in hours and minutes, rounded up`() {
        assertEquals("5 h 12 min", formatWait(minutes(312)))
        assertEquals("45 min", formatWait(minutes(45)))
        assertEquals("2 h", formatWait(minutes(120)))
        assertEquals("1 min", formatWait(1_000))
    }

    @Test
    fun `history names the game in words and does not call a push a defeat`() {
        assertEquals("Cara o cruz\nSin premio, apostaste 5 min", historyLine("coin_flip", false, 5))
        assertEquals("Reto\nMinutos ganados", historyLine("reto", true, 0))
        assertEquals("Con amigos\nMovimiento de una apuesta", historyLine("online", true, 0))
        assertEquals("Bacará\nGanada, apostaste 10 min", historyLine("bacará", true, 10))
    }
}
