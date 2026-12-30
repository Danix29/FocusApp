package com.focuslock.app.update

import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

data class ReleaseInfo(val versionCode: Int, val versionName: String, val sha256: String, val apkUrl: String)

/**
 * Reads the published release manifest and downloads its APK. The hash guards
 * against broken downloads; Android itself rejects an APK signed by another key.
 */
class UpdateClient(
    private val manifestUrl: String,
    private val allowInsecure: Boolean,
    private val open: (String) -> InputStream
) {
    /** @throws IOException if the manifest cannot be read or is invalid. */
    fun newerRelease(installedCode: Int): ReleaseInfo? {
        val text = open(manifestUrl).use { it.readNBytesCompat(MAX_MANIFEST_BYTES).decodeToString() }
        val release = parse(text)
        return release.takeIf { it.versionCode > installedCode }
    }

    /** @throws IOException on network failure or hash mismatch; [target] is then removed. */
    fun download(release: ReleaseInfo, target: File) {
        val digest = MessageDigest.getInstance("SHA-256")
        var completed = false
        try {
            open(release.apkUrl).use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                    }
                }
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (actual != release.sha256) throw IOException("SHA-256 mismatch for ${release.apkUrl}")
            completed = true
        } finally {
            if (!completed) target.delete()
        }
    }

    private fun parse(text: String): ReleaseInfo {
        val release = try {
            val json = JSONObject(text)
            ReleaseInfo(
                json.getInt("versionCode"),
                json.getString("versionName"),
                json.getString("sha256").lowercase(),
                json.getString("apkUrl")
            )
        } catch (e: JSONException) {
            throw IOException("Invalid release manifest", e)
        }
        if (!SHA256.matches(release.sha256)) throw IOException("Invalid SHA-256 in release manifest")
        if (!allowInsecure && !release.apkUrl.startsWith("https://")) throw IOException("APK URL is not HTTPS")
        return release
    }

    private fun InputStream.readNBytesCompat(limit: Int): ByteArray {
        val buffer = ByteArray(limit)
        var size = 0
        while (size < limit) {
            val read = read(buffer, size, limit - size)
            if (read < 0) break
            size += read
        }
        return buffer.copyOf(size)
    }

    private companion object {
        const val MAX_MANIFEST_BYTES = 16 * 1024
        val SHA256 = Regex("[0-9a-f]{64}")
    }
}
