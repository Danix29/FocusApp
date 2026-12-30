package com.focuslock.app.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import com.focuslock.app.ui.BlockOverlayActivity

class AppBlockerService : AccessibilityService() {

    private var lastBlockedPackage: String? = null
    private var lastBlockTime: Long = 0L

    private val handler = Handler(Looper.getMainLooper())
    private val recheck = Runnable { apply(monitor.onRecheck()) }
    private val monitor = BlockMonitor(
        isActivity = ::isActivity,
        isExempt = { SafeApps.alwaysSafePackages(this).contains(it) },
        isScreenInUse = ::isScreenInUse
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        apply(monitor.onWindowChanged(packageName, event.className?.toString().orEmpty()))
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacks(recheck)
        super.onDestroy()
    }

    private fun apply(decision: BlockMonitor.Decision) {
        if (decision == BlockMonitor.Decision.Unchanged) return
        handler.removeCallbacks(recheck)
        when (decision) {
            is BlockMonitor.Decision.RecheckIn -> handler.postDelayed(recheck, decision.millis)
            is BlockMonitor.Decision.Block -> block(decision.packageName)
            else -> Unit
        }
    }

    private fun block(packageName: String) {
        val now = System.currentTimeMillis()
        if (packageName == lastBlockedPackage && now - lastBlockTime < 800) return
        lastBlockedPackage = packageName
        lastBlockTime = now

        val intent = Intent(this, BlockOverlayActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        intent.putExtra(BlockOverlayActivity.EXTRA_BLOCKED_PACKAGE, packageName)
        startActivity(intent)
    }

    private fun isScreenInUse(): Boolean =
        getSystemService(PowerManager::class.java).isInteractive &&
            !getSystemService(KeyguardManager::class.java).isKeyguardLocked

    private fun isActivity(packageName: String, className: String): Boolean = try {
        packageManager.getActivityInfo(ComponentName(packageName, className), 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
}
