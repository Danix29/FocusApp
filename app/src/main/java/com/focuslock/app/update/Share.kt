package com.focuslock.app.update

import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter

/** Always points at the APK of the newest published release. */
const val DOWNLOAD_URL = "https://github.com/Danix29/FocusApp/releases/latest/download/FocusLock.apk"

fun qrMatrix(content: String, size: Int): BitMatrix =
    QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
