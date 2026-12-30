package com.focuslock.app.ui

import androidx.lifecycle.ViewModel
import com.focuslock.app.games.BlackjackGame
import com.focuslock.app.games.BlackjackRound
import com.focuslock.app.restrict.RestrictionManager

/** Keeps the dealt hand across activity recreation. */
class BlackjackViewModel : ViewModel() {

    /** Null when a cooldown is active and no hand may be dealt. */
    val round: BlackjackRound? by lazy {
        RestrictionManager.settleAbandonedRound()
        if (RestrictionManager.canPlayNow()) BlackjackRound(BlackjackGame()) else null
    }
}
