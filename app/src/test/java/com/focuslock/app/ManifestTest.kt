package com.focuslock.app

import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Without these queries Android 11+ hides most installed apps from us. */
class ManifestTest {

    private val document by lazy {
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/AndroidManifest.xml"))
    }

    private val queriedCategories: List<String> by lazy {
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

    @Test
    fun `network constrained update jobs are allowed`() {
        // JobScheduler throws at startup without it when targeting Android 14+.
        val permissions = document.getElementsByTagName("uses-permission")
        val names = (0 until permissions.length).map { (permissions.item(it) as Element).getAttribute("android:name") }

        assertTrue("android.permission.ACCESS_NETWORK_STATE" in names)
    }
}

