package com.focuslock.app.ui

import androidx.lifecycle.ViewModel
import com.focuslock.app.games.PokerRound

/** Keeps the dealt hand and the held cards across activity recreation. */
class PokerViewModel : ViewModel() {
    var round: PokerRound? = null
    val held = mutableSetOf<Int>()
}
