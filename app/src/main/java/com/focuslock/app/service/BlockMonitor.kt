package com.focuslock.app.service

import com.focuslock.app.restrict.RestrictionManager

/**
 * Decides when the app in front must be blocked, including when its free
 * window runs out while the user stays inside it.
 */
class BlockMonitor(
    private val isActivity: (String, String) -> Boolean,
    private val isExempt: (String) -> Boolean
) {
    sealed interface Decision {
        data class Block(val packageName: String) : Decision
        data class RecheckIn(val millis: Long) : Decision
        object Idle : Decision
        object Unchanged : Decision
    }

    private var foreground: String? = null

    fun onWindowChanged(packageName: String, className: String): Decision {
        // Keyboards, dialogs and the notification shade are not a change of app.
        if (!RestrictionManager.isSelected(packageName) && !isActivity(packageName, className)) {
            return Decision.Unchanged
        }
        foreground = packageName
        return onRecheck()
    }

    fun onRecheck(): Decision {
        val current = foreground ?: return Decision.Idle
        if (!RestrictionManager.isSelected(current) || isExempt(current)) return Decision.Idle
        if (RestrictionManager.isAppBlocked(current)) return Decision.Block(current)
        // Capped because Handler delays stall while the device sleeps.
        return Decision.RecheckIn(RestrictionManager.freeMillisRemaining().coerceAtMost(MAX_DELAY_MS))
    }

    private companion object {
        const val MAX_DELAY_MS = 5_000L
    }
}
