package com.focuslock.app

import com.focuslock.app.update.ReleaseInfo
import com.focuslock.app.update.UpdateClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class UpdateClientTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val apk = "fake apk".toByteArray()
    private val sha = "4a1ae2a4a5ad90a0e2a6d0b1fcd37ab8ac5ab9a8b1d1e3f0a9c2b7d6e5f4a3b2"
    private val realSha = java.security.MessageDigest.getInstance("SHA-256").digest(apk)
        .joinToString("") { "%02x".format(it) }

    private fun manifest(code: Int = 10200, hash: String = realSha, url: String = "https://host/app.apk") =
        """{"versionCode":$code,"versionName":"1.2.0","sha256":"$hash","apkUrl":"$url"}"""

    private fun client(manifest: String, allowInsecure: Boolean = false) = UpdateClient(
        manifestUrl = "https://host/version.json",
        allowInsecure = allowInsecure,
        open = { url -> (if (url.endsWith(".json")) manifest.toByteArray() else apk).inputStream() }
    )

    @Test
    fun `newer version is offered`() {
        val expected = ReleaseInfo(10200, "1.2.0", realSha, "https://host/app.apk")

        assertEquals(expected, client(manifest()).newerRelease(installedCode = 10100))
    }

    @Test
    fun `same or older version is ignored`() {
        assertNull(client(manifest()).newerRelease(installedCode = 10200))
        assertNull(client(manifest()).newerRelease(installedCode = 10300))
    }

    @Test
    fun `malformed manifest is rejected`() {
        val broken = listOf("", "<html>404</html>", "{}", manifest(hash = "abc"))

        broken.forEach {
            assertThrows(IOException::class.java) { client(it).newerRelease(installedCode = 1) }
        }
    }

    @Test
    fun `plain http download is rejected outside debug`() {
        val insecure = manifest(url = "http://host/app.apk")

        assertThrows(IOException::class.java) { client(insecure).newerRelease(installedCode = 1) }
        assertEquals(10200, client(insecure, allowInsecure = true).newerRelease(1)?.versionCode)
    }

    @Test
    fun `download is kept when the hash matches`() {
        val target = File(folder.root, "update.apk")

        client(manifest()).download(client(manifest()).newerRelease(1)!!, target)

        assertEquals("fake apk", target.readText())
    }

    @Test
    fun `tampered download is deleted`() {
        val target = File(folder.root, "update.apk")
        val tampered = client(manifest(hash = sha))

        assertThrows(IOException::class.java) { tampered.download(tampered.newerRelease(1)!!, target) }
        assertFalse(target.exists())
    }
}
