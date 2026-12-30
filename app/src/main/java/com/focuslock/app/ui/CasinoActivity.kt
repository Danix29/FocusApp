package com.focuslock.app.ui

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

/** A game screen: owns the music and the sound toggle. */
abstract class CasinoActivity : AppCompatActivity() {

    protected lateinit var audio: CasinoAudio
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audio = CasinoAudio(this)
    }

    protected fun bindSoundToggle(button: Button) {
        fun label() {
            button.text = if (audio.muted) "Activar sonido" else "Silenciar"
        }
        label()
        button.setOnClickListener {
            audio.muted = !audio.muted
            label()
        }
    }

    override fun onStart() {
        super.onStart()
        audio.startMusic()
    }

    override fun onStop() {
        audio.stopMusic()
        super.onStop()
    }

    override fun onDestroy() {
        audio.release()
        super.onDestroy()
    }
}
