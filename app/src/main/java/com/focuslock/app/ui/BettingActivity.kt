package com.focuslock.app.ui

import android.view.View
import android.widget.TextView
import com.focuslock.app.databinding.ViewBetBinding
import com.focuslock.app.restrict.RestrictionManager

/** A game screen where a chip starts a round that resolves after a short animation. */
abstract class BettingActivity : CasinoActivity() {

    private var pending: Runnable? = null
    private var anchor: View? = null

    protected fun showBalance(view: TextView) {
        view.text = "Saldo: ${formatTime(RestrictionManager.balanceMillis())}"
    }

    /** Blocks the chips until [reveal] runs. The round must already be settled. */
    protected fun afterAnimation(view: View, chips: ViewBetBinding, delayMs: Long, reveal: () -> Unit) {
        listOf(chips.btnBet1, chips.btnBet5, chips.btnBet10, chips.btnBetAll).forEach {
            it.isEnabled = false
            it.alpha = 0.35f
        }
        anchor = view
        pending = Runnable(reveal).also { view.postDelayed(it, delayMs) }
    }

    protected fun outcome(stake: Int, multiplier: Double): String {
        audio.play(if (multiplier > 1) CasinoAudio.Effect.WIN else CasinoAudio.Effect.LOSE)
        return when {
            multiplier > 1 -> "Cobras ${trim(stake * multiplier)} min"
            multiplier == 1.0 -> "Recuperas tu apuesta"
            else -> "Pierdes $stake min"
        }
    }

    private fun trim(minutes: Double) =
        if (minutes == minutes.toLong().toDouble()) minutes.toLong().toString() else "%.2f".format(minutes)

    override fun onDestroy() {
        pending?.let { anchor?.removeCallbacks(it) }
        super.onDestroy()
    }
}
