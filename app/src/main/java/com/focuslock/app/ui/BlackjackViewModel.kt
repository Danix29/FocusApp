package com.focuslock.app.ui

import androidx.lifecycle.ViewModel
import com.focuslock.app.games.BlackjackRound

/** Keeps the dealt hand across activity recreation. */
class BlackjackViewModel : ViewModel() {
    var round: BlackjackRound? = null
}
