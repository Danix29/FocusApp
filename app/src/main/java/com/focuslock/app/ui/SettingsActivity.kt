package com.focuslock.app.ui

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.focuslock.app.data.GameSettings
import com.focuslock.app.databinding.ActivitySettingsBinding
import com.focuslock.app.restrict.RestrictionManager

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val current = RestrictionManager.settings()
        val shown = RestrictionManager.pendingSettings() ?: current
        binding.etDailyBank.setText(shown.dailyBankMinutes.toString())
        binding.etEarnCap.setText(shown.dailyEarnCapMinutes.toString())
        binding.etWinProbability.setText(shown.winProbabilityPercent.toString())
        binding.etResetHour.setText(shown.dailyResetHour.toString())
        binding.tvApplies.text =
            "Los cambios se aplican mañana, a las %02d:00.".format(current.dailyResetHour)

        binding.btnSave.setOnClickListener { save() }
        showThemes()
        showSound()
        binding.btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        binding.btnBack.setOnClickListener { finish() }
    }

    private fun showThemes() {
        val chosen = AppTheme.current(this)
        AppTheme.values().forEach { theme ->
            binding.themes.action(if (theme == chosen) "${theme.label} (actual)" else theme.label, theme != chosen) {
                AppTheme.choose(this, theme)
                recreate()
            }
        }
    }

    private fun showSound() {
        val audio = AudioSettings(this)
        binding.swMusic.isChecked = audio.music
        binding.swEffects.isChecked = audio.effects
        binding.swMusic.setOnCheckedChangeListener { _, on -> audio.music = on }
        binding.swEffects.setOnCheckedChangeListener { _, on -> audio.effects = on }
    }

    private fun save() {
        val values = listOf(binding.etDailyBank, binding.etEarnCap, binding.etWinProbability, binding.etResetHour)
            .map { it.text.toString().toIntOrNull() }
        if (values.any { it == null }) {
            Toast.makeText(this, "Revisa los campos, hay valores inválidos.", Toast.LENGTH_SHORT).show()
            return
        }
        val (bank, cap, probability, hour) = values.requireNoNulls()
        RestrictionManager.updateSettings(
            GameSettings(
                dailyBankMinutes = bank.coerceIn(1, 720),
                dailyEarnCapMinutes = cap.coerceIn(0, 240),
                winProbabilityPercent = probability.coerceIn(1, 95),
                dailyResetHour = hour.coerceIn(0, 23)
            )
        )
        Toast.makeText(this, "Guardado. Se aplica mañana.", Toast.LENGTH_SHORT).show()
        finish()
    }
}
