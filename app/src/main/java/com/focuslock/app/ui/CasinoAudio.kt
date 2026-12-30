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
    private val preferences = appContext.getSharedPreferences("casino_audio", Context.MODE_PRIVATE)
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attributes).build()
    private val sounds = Effect.values().associateWith { pool.load(appContext, it.resource, 1) }
    private var music: MediaPlayer? = null

    var muted: Boolean
        get() = preferences.getBoolean("muted", false)
        set(value) {
            preferences.edit().putBoolean("muted", value).apply()
            if (value) stopMusic() else startMusic()
        }

    private val ringerNormal get() = manager.ringerMode == AudioManager.RINGER_MODE_NORMAL

    fun startMusic() {
        if (music != null || !mayPlayMusic(muted, ringerNormal, manager.isMusicActive)) return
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
        if (muted || !ringerNormal) return
        sounds[effect]?.let { pool.play(it, 1f, 1f, 1, 0, 1f) }
    }

    fun release() {
        stopMusic()
        pool.release()
    }
}
