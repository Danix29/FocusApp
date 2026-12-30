package com.focuslock.app.ui

import androidx.lifecycle.ViewModel
import com.focuslock.app.games.BlackjackRound

/** Keeps the dealt hand across activity recreation. */
class BlackjackViewModel : ViewModel() {
    var round: BlackjackRound? = null
    /** The win or lose sound has already played for [round]. */
    var announced = false
}
