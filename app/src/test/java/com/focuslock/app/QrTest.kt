package com.focuslock.app

import com.focuslock.app.update.DOWNLOAD_URL
import com.focuslock.app.update.qrMatrix
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Test

class QrTest {

    @Test
    fun `share code decodes back to the download link`() {
        val size = 600
        val matrix = qrMatrix(DOWNLOAD_URL, size)
        val pixels = IntArray(size * size) { if (matrix[it % size, it / size]) 0x000000 else 0xFFFFFF }
        val bitmap = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(size, size, pixels)))

        assertEquals(DOWNLOAD_URL, QRCodeReader().decode(bitmap).text)
    }
}
