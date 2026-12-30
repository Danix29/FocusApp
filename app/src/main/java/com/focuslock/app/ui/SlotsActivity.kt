package com.focuslock.app.ui

import android.os.Bundle
import com.focuslock.app.databinding.ActivitySlotsBinding
import com.focuslock.app.games.SlotSymbol
import com.focuslock.app.games.playSlots

class SlotsActivity : BettingActivity() {

    private lateinit var binding: ActivitySlotsBinding
    private val reels by lazy { listOf(binding.reel1, binding.reel2, binding.reel3) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySlotsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        reels.forEach { it.text = SlotSymbol.SEVEN.face }
        binding.tvPaytable.text = SlotSymbol.values().joinToString("\n") {
            "${it.face}  ${it.face}  ${it.face}    ×${it.triple.toInt()}"
        } + "\nDos ${SlotSymbol.CHERRY.face}    ×2"
        bindSoundToggle(binding.btnSound)
        binding.btnExit.setOnClickListener { finish() }
        ready()
    }

    private fun ready() {
        showBalance(binding.tvBalance)
        binding.bet.bind(::spin)
    }

    private fun spin(stake: Int) {
        val spin = playSlots(stake) ?: return ready()
        audio.play(CasinoAudio.Effect.CHIP)
        binding.tvResult.text = ""
        // Each reel stops a little after the one before it.
        reels.forEachIndexed { index, reel ->
            val steps = 8 + index * 4
            repeat(steps) { step ->
                reel.postDelayed({
                    reel.text = SlotSymbol.values()[(step + index * 2) % SlotSymbol.values().size].face
                    if (step == steps - 1) {
                        reel.text = spin.reels[index].face
                        audio.play(CasinoAudio.Effect.CARD)
                    }
                }, step * STEP_MS)
            }
        }
        afterAnimation(binding.root, binding.bet, STEP_MS * 17) {
            binding.tvResult.text = outcome(stake, spin.multiplier)
            ready()
        }
    }

    private companion object {
        const val STEP_MS = 90L
    }
}
