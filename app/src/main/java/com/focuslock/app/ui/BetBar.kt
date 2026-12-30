package com.focuslock.app.ui

import com.focuslock.app.databinding.ViewBetBinding
import com.focuslock.app.restrict.RestrictionManager

/** Enables only the stakes the balance covers. */
fun ViewBetBinding.bind(onBet: (Int) -> Unit) {
    val balance = RestrictionManager.balanceMinutes()
    listOf(btnBet1 to 1, btnBet5 to 5, btnBet10 to 10, btnBetAll to balance).forEach { (button, stake) ->
        button.isEnabled = stake in 1..balance
        button.alpha = if (button.isEnabled) 1f else 0.35f
        button.setOnClickListener { onBet(stake) }
    }
    btnBetAll.text = "Todo"
}
