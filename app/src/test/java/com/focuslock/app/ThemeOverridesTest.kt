package com.focuslock.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ThemeOverridesTest {

    private val res = File("src/main/res")

    /** Style name to the names of the items it sets. */
    private fun styles(directory: File): Map<String, Set<String>> =
        directory.listFiles { file -> file.extension == "xml" }.orEmpty().flatMap { file ->
            val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
            document.getElementsByTagName("style").let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }
        }.associate { style ->
            val items = style.getElementsByTagName("item")
            style.getAttribute("name") to (0 until items.length).map { (items.item(it) as Element).getAttribute("name") }.toSet()
        }

    // A qualified resource replaces the whole style on matching devices: anything it leaves out is gone.
    @Test
    fun `a style redeclared for an Android version keeps every item of the default one`() {
        val defaults = styles(File(res, "values"))
        assertTrue(defaults.isNotEmpty())
        val qualified = res.listFiles { file -> file.name.startsWith("values-") }.orEmpty()

        val lost = qualified.flatMap { directory ->
            styles(directory).flatMap { (name, items) ->
                (defaults[name].orEmpty() - items).map { "${directory.name}/$name loses $it" }
            }
        }

        assertEquals(emptyList<String>(), lost)
    }

    @Test
    fun `no style exists only for some Android versions`() {
        val defaults = styles(File(res, "values")).keys
        val qualified = res.listFiles { file -> file.name.startsWith("values-") }.orEmpty()

        assertEquals(emptySet<String>(), qualified.flatMap { styles(it).keys }.toSet() - defaults)
    }
}
