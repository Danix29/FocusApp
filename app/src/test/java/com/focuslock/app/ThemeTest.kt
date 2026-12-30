package com.focuslock.app

import com.focuslock.app.ui.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeTest {

    @Test
    fun `a stored theme is restored`() {
        AppTheme.values().forEach { assertEquals(it, AppTheme.fromId(it.id)) }
    }

    @Test
    fun `an unknown or missing theme falls back to the felt table`() {
        assertEquals(AppTheme.FELT, AppTheme.fromId(null))
        assertEquals(AppTheme.FELT, AppTheme.fromId("neon"))
    }
}
