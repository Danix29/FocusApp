package com.focuslock.app

import com.focuslock.app.games.SlotSymbol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SlotFacesTest {

    @Test
    fun `reel faces are distinct plain symbols, never emoji`() {
        val faces = SlotSymbol.values().map { it.face }

        assertEquals(faces.size, faces.toSet().size)
        // Emoji live above the basic plane; a suit needs U+FE0E to stay as text.
        faces.forEach { face ->
            assertTrue(face, face.codePoints().allMatch { it < 0x2700 || it == 0xFE0E })
            assertTrue(face, face.none { it in "⭐" })
        }
    }
}
