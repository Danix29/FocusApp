package com.focuslock.app.ui

import android.os.Bundle
import android.widget.Button
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

/** A game screen: owns the music and the sound toggle. */
abstract class CasinoActivity : AppCompatActivity() {

    protected lateinit var audio: CasinoAudio
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audio = CasinoAudio(this)
    }

    /** Leaving through [button] or the back gesture asks first while a stake is in play. */
    protected fun guardExit(button: Button, stakeInPlay: () -> Int?) {
        val leave = {
            val stake = stakeInPlay()
            if (stake == null) {
                finish()
            } else {
                AlertDialog.Builder(this)
                    .setTitle("¿Dejar la mano?")
                    .setMessage("Perderás tu apuesta de $stake min.")
                    .setPositiveButton("Dejarla") { _, _ -> finish() }
                    .setNegativeButton("Seguir jugando", null)
                    .show()
                Unit
            }
        }
        button.setOnClickListener { leave() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = leave()
        })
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
