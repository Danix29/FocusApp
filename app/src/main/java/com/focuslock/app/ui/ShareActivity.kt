package com.focuslock.app.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.focuslock.app.BuildConfig
import com.focuslock.app.databinding.ActivityShareBinding
import com.focuslock.app.update.DOWNLOAD_URL
import com.focuslock.app.update.qrMatrix

class ShareActivity : AppCompatActivity() {

    private lateinit var binding: ActivityShareBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityShareBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivQr.setImageBitmap(qrBitmap(DOWNLOAD_URL))
        binding.tvLink.text = DOWNLOAD_URL
        binding.tvVersion.text = "Versión ${BuildConfig.VERSION_NAME}"
        binding.btnShareLink.setOnClickListener {
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, DOWNLOAD_URL)
            startActivity(Intent.createChooser(send, "Compartir FocusLock"))
        }
    }

    private fun qrBitmap(content: String): Bitmap {
        val matrix = qrMatrix(content, SIZE_PX)
        val pixels = IntArray(SIZE_PX * SIZE_PX) {
            if (matrix[it % SIZE_PX, it / SIZE_PX]) Color.BLACK else Color.WHITE
        }
        return Bitmap.createBitmap(pixels, SIZE_PX, SIZE_PX, Bitmap.Config.RGB_565)
    }

    private companion object {
        const val SIZE_PX = 600
    }
}
