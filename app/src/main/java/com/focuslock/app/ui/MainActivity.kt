package com.focuslock.app.ui

import com.focuslock.app.R
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.accessibility.AccessibilityManager
import androidx.appcompat.app.AppCompatActivity
import com.focuslock.app.databinding.ActivityMainBinding
import com.focuslock.app.games.CoinFlipGame
import com.focuslock.app.games.DiceGame
import com.focuslock.app.online.Online
import com.focuslock.app.restrict.RestrictionManager
import com.focuslock.app.service.AppBlockerService
import com.focuslock.app.update.Updater
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            render()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnEnableAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        binding.btnBlackjack.setOnClickListener {
            startActivity(Intent(this, BlackjackActivity::class.java))
        }
        binding.btnCoinFlip.setOnClickListener { openQuickGame(CoinFlipGame.id) }
        binding.btnDice.setOnClickListener { openQuickGame(DiceGame.id) }
        binding.btnChallenge.setOnClickListener {
            startActivity(Intent(this, ChallengeActivity::class.java))
        }
        mapOf(
            binding.btnRoulette to RouletteActivity::class.java,
            binding.btnSlots to SlotsActivity::class.java,
            binding.btnPoker to PokerActivity::class.java,
            binding.btnBaccarat to BaccaratActivity::class.java,
            binding.btnMemory to MemoryActivity::class.java
        ).forEach { (button, screen) ->
            button.setOnClickListener { startActivity(Intent(this, screen)) }
        }
        binding.btnOnline.setOnClickListener {
            startActivity(Intent(this, OnlineActivity::class.java))
        }
        binding.btnSelectApps.setOnClickListener {
            startActivity(Intent(this, AppSelectionActivity::class.java))
        }
        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        binding.btnShare.setOnClickListener {
            startActivity(Intent(this, ShareActivity::class.java))
        }
        binding.btnUpdate.setOnClickListener { onUpdateClicked() }
        binding.btnHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
        binding.btnEmergency.setOnClickListener {
            startActivity(Intent(this, EmergencyActivity::class.java))
        }
    }

    private fun openQuickGame(id: String) {
        startActivity(
            Intent(this, SimpleGameActivity::class.java).putExtra(SimpleGameActivity.EXTRA_GAME_ID, id)
        )
    }

    override fun onResume() {
        super.onResume()
        // Collects what friends' bets have won or lost since the last visit.
        Online.sync(applicationContext)
        handler.post(tick)
        val appContext = applicationContext
        thread(name = "update-check") { Updater.fetch(appContext) }
    }

    private fun onUpdateClicked() {
        if (packageManager.canRequestPackageInstalls()) {
            val appContext = applicationContext
            thread(name = "update-install") { Updater.install(appContext) }
        } else {
            startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
            )
        }
    }

    private fun renderUpdate() {
        val release = (Updater.status as? Updater.Status.Ready)?.release
        binding.btnUpdate.visibility = if (release == null) View.GONE else View.VISIBLE
        if (release == null) return
        binding.btnUpdate.text = if (packageManager.canRequestPackageInstalls()) {
            "Actualizar a ${release.versionName}"
        } else {
            "Permitir actualizaciones (${release.versionName} disponible)"
        }
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tick)
    }

    private fun render() {
        renderUpdate()
        binding.cardPermission.visibility = if (isAccessibilityServiceEnabled()) View.GONE else View.VISIBLE

        val balance = RestrictionManager.balanceMillis()
        binding.tvStateValue.text = formatTime(balance)
        binding.tvStateValue.setTextColor(
            themeColor(if (balance > 0) R.attr.flHighlight else R.attr.flDangerText)
        )
        binding.tvStateDetail.text = if (balance > 0) {
            "Solo se gasta mientras usas las apps bloqueadas."
        } else {
            "Sin saldo: las apps bloqueadas no se abrirán hasta mañana."
        }
        val canBet = RestrictionManager.balanceMinutes() >= 1
        binding.btnBlackjack.isEnabled = canBet
        binding.btnCoinFlip.isEnabled = canBet
        binding.btnDice.isEnabled = canBet
        listOf(binding.btnRoulette, binding.btnSlots, binding.btnPoker, binding.btnBaccarat)
            .forEach { it.isEnabled = canBet }
        val remaining = RestrictionManager.earnRemainingMinutes()
        binding.btnChallenge.isEnabled = remaining > 0
        binding.btnMemory.isEnabled = remaining > 0
        // A custom tile colour has no disabled look of its own.
        listOf(
            binding.btnBlackjack, binding.btnRoulette, binding.btnSlots, binding.btnPoker, binding.btnBaccarat,
            binding.btnCoinFlip, binding.btnDice, binding.btnChallenge, binding.btnMemory
        ).forEach { it.alpha = if (it.isEnabled) 1f else 0.4f }
        binding.btnChallenge.text = "Cálculo (+$remaining)"
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val am = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        return enabledServices.any {
            it.resolveInfo.serviceInfo.packageName == packageName &&
                it.resolveInfo.serviceInfo.name == AppBlockerService::class.java.name
        }
    }
}
