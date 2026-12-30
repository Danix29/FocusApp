package com.focuslock.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import com.focuslock.app.R

/** Lounge loop and table sounds. Stays quiet in silent mode or over other audio. */
class CasinoAudio(context: Context) {

    enum class Effect(val resource: Int) {
        CARD(R.raw.sfx_card), CHIP(R.raw.sfx_chip), WIN(R.raw.sfx_win), LOSE(R.raw.sfx_lose)
    }

    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attributes).build()
    private val sounds = Effect.values().associateWith { pool.load(appContext, it.resource, 1) }
    private var music: MediaPlayer? = null

    private val settings = AudioSettings(appContext)

    /** The in-game button silences or restores both at once. */
    var muted: Boolean
        get() = !settings.music && !settings.effects
        set(value) {
            settings.music = !value
            settings.effects = !value
            if (value) stopMusic() else startMusic()
        }

    private val ringerNormal get() = manager.ringerMode == AudioManager.RINGER_MODE_NORMAL

    fun startMusic() {
        if (music != null || !mayPlayMusic(!settings.music, ringerNormal, manager.isMusicActive)) return
        music = MediaPlayer.create(appContext, R.raw.music_lounge, attributes, manager.generateAudioSessionId())?.apply {
            isLooping = true
            setVolume(0.45f, 0.45f)
            start()
        }
    }

    fun stopMusic() {
        music?.release()
        music = null
    }

    fun play(effect: Effect) {
        if (!settings.effects || !ringerNormal) return
        sounds[effect]?.let { pool.play(it, 1f, 1f, 1, 0, 1f) }
    }

    fun release() {
        stopMusic()
        pool.release()
    }
}

class AudioSettings(context: Context) {
    private val preferences = context.getSharedPreferences("casino_audio", Context.MODE_PRIVATE)

    // "muted" is the single switch of earlier versions.
    var music: Boolean
        get() = preferences.getBoolean("music", !preferences.getBoolean("muted", false))
        set(value) = preferences.edit().putBoolean("music", value).apply()

    var effects: Boolean
        get() = preferences.getBoolean("effects", !preferences.getBoolean("muted", false))
        set(value) = preferences.edit().putBoolean("effects", value).apply()
}
