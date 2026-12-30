package com.focuslock.app.service

import com.focuslock.app.restrict.RestrictionManager

/**
 * Spends the wallet while a selected app is in front and decides when it must
 * be blocked, including when the balance runs out while the user stays inside.
 */
class BlockMonitor(
    private val isActivity: (String, String) -> Boolean,
    private val isExempt: (String) -> Boolean,
    private val isScreenInUse: () -> Boolean
) {
    sealed interface Decision {
        data class Block(val packageName: String) : Decision
        data class RecheckIn(val millis: Long) : Decision
        object Idle : Decision
        object Unchanged : Decision
    }

    private var foreground: String? = null
    private var chargingSince: Long? = null

    fun onWindowChanged(packageName: String, className: String): Decision {
        // Keyboards, dialogs and the notification shade are not a change of app.
        if (!RestrictionManager.isSelected(packageName) && !isActivity(packageName, className)) {
            return Decision.Unchanged
        }
        charge()
        foreground = packageName
        return evaluate()
    }

    fun onRecheck(): Decision {
        charge()
        return evaluate()
    }

    private fun charge() {
        val since = chargingSince ?: return
        chargingSince = null
        if (!isScreenInUse()) return
        // Capped so a recheck delayed by deep sleep cannot drain the wallet.
        RestrictionManager.spend((RestrictionManager.now() - since).coerceIn(0, MAX_CHARGE_MS))
    }

    private fun evaluate(): Decision {
        val current = foreground ?: return Decision.Idle
        if (!RestrictionManager.isSelected(current) || isExempt(current)) return Decision.Idle
        if (!isScreenInUse()) return Decision.RecheckIn(MAX_DELAY_MS)
        if (RestrictionManager.isAppBlocked(current)) return Decision.Block(current)
        chargingSince = RestrictionManager.now()
        return Decision.RecheckIn(RestrictionManager.balanceMillis().coerceAtMost(MAX_DELAY_MS))
    }

    private companion object {
        const val MAX_DELAY_MS = 5_000L
        const val MAX_CHARGE_MS = 10_000L
    }
}
