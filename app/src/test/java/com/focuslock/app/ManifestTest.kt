package com.focuslock.app

import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Without these queries Android 11+ hides most installed apps from us. */
class ManifestTest {

    private val queriedCategories: List<String> by lazy {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/AndroidManifest.xml"))
        val queries = document.getElementsByTagName("queries")
        (0 until queries.length).flatMap { index ->
            val categories = (queries.item(index) as Element).getElementsByTagName("category")
            (0 until categories.length).map { (categories.item(it) as Element).getAttribute("android:name") }
        }
    }

    @Test
    fun `launchable apps are visible`() {
        assertTrue("android.intent.category.LAUNCHER" in queriedCategories)
    }

    @Test
    fun `home launcher is visible`() {
        assertTrue("android.intent.category.HOME" in queriedCategories)
    }
}
