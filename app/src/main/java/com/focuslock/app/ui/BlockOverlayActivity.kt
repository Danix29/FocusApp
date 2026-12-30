package com.focuslock.app.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.focuslock.app.databinding.ActivityBlockOverlayBinding
import com.focuslock.app.restrict.RestrictionManager

class BlockOverlayActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"
    }

    private lateinit var binding: ActivityBlockOverlayBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBlockOverlayBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val blockedPackage = intent.getStringExtra(EXTRA_BLOCKED_PACKAGE)
        binding.tvBlockedApp.text = "${appLabel(blockedPackage)} está en pausa"
        val icon = blockedPackage?.let { loadIcon(it) }
        binding.ivApp.setImageDrawable(icon)
        binding.ivApp.visibility = if (icon == null) View.GONE else View.VISIBLE

        binding.btnChallenge.setOnClickListener {
            startActivity(Intent(this, ChallengeActivity::class.java))
        }
        binding.btnEmergency.setOnClickListener {
            startActivity(Intent(this, EmergencyActivity::class.java))
        }
        binding.btnGoHome.setOnClickListener { goHome() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })
    }

    override fun onResume() {
        super.onResume()
        // Minutes may have been earned in the challenge.
        if (RestrictionManager.balanceMillis() > 0) return finish()

        val hour = RestrictionManager.settings().dailyResetHour
        val remaining = RestrictionManager.earnRemainingMinutes()
        binding.tvWait.text = formatWait(millisUntilReset(RestrictionManager.now(), hour))
        binding.tvInfo.text = "Tu saldo de hoy se ha gastado. Se recarga a las %02d:00.".format(hour)
        binding.btnChallenge.visibility = if (remaining > 0) View.VISIBLE else View.GONE
        binding.btnChallenge.text = "Resolver un reto y ganar hasta $remaining min"
    }

    private fun goHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        homeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(homeIntent)
        finish()
    }

    private fun appLabel(packageName: String?): String {
        if (packageName == null) return "una app bloqueada"
        return try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            packageName
        }
    }

    private fun loadIcon(packageName: String) = try {
        packageManager.getApplicationIcon(packageName)
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }
}
