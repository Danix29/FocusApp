package com.focuslock.app.ui

import android.os.Bundle
import android.widget.Button
import androidx.core.widget.doAfterTextChanged
import com.focuslock.app.databinding.ActivityRouletteBinding
import com.focuslock.app.games.Roulette
import com.focuslock.app.games.RouletteBet
import com.focuslock.app.games.playRoulette

class RouletteActivity : BettingActivity() {

    private lateinit var binding: ActivityRouletteBinding
    private lateinit var choices: Choices<RouletteBet?>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRouletteBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val options: Map<Button, RouletteBet?> = with(binding) {
            mapOf(
                btnRed to RouletteBet.Red, btnBlack to RouletteBet.Black,
                btnEven to RouletteBet.Even, btnOdd to RouletteBet.Odd,
                btnLow to RouletteBet.Low, btnHigh to RouletteBet.High,
                btnDozen1 to RouletteBet.Dozen(1), btnDozen2 to RouletteBet.Dozen(2),
                btnDozen3 to RouletteBet.Dozen(3)
            )
        }
        choices = Choices(options, RouletteBet.Red)
        // Typing a number replaces the outside bet; tapping a button clears the number.
        binding.etNumber.doAfterTextChanged {
            if (!it.isNullOrEmpty()) choices.select(null)
            describe()
        }
        options.forEach { (button, bet) ->
            button.setOnClickListener {
                binding.etNumber.text.clear()
                choices.select(bet)
                describe()
            }
        }
        bindSoundToggle(binding.btnSound)
        binding.btnExit.setOnClickListener { finish() }
        describe()
        ready()
    }

    private fun currentBet(): RouletteBet? {
        choices.selected?.let { return it }
        val number = binding.etNumber.text.toString().toIntOrNull() ?: return null
        return if (number in 0..36) RouletteBet.Number(number) else null
    }

    private fun describe() {
        val bet = currentBet()
        binding.tvChoice.text =
            if (bet == null) "Elige una apuesta o un número del 0 al 36"
            else "${bet.label}: paga ×${bet.multiplier}"
    }

    private fun ready() {
        showBalance(binding.tvBalance)
        binding.bet.bind(::spin)
    }

    private fun spin(stake: Int) {
        val bet = currentBet()
        if (bet == null) {
            binding.tvResult.text = "Antes de girar, elige una apuesta o un número del 0 al 36."
            return
        }
        val spin = playRoulette(stake, bet) ?: return ready()
        audio.play(CasinoAudio.Effect.CHIP)
        binding.tvResult.text = ""
        binding.wheel.spinTo(spin.number, SPIN_MS)
        afterAnimation(binding.root, binding.bet, SPIN_MS) {
            val colour = when {
                spin.number == 0 -> "verde"
                spin.number in Roulette.RED_NUMBERS -> "rojo"
                else -> "negro"
            }
            binding.tvResult.text = "Sale el ${spin.number} $colour\n${outcome(stake, spin.multiplier.toDouble())}"
            ready()
        }
    }

    private companion object {
        const val SPIN_MS = 3000L
    }
}
