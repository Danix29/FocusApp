package com.focuslock.app.ui

import android.os.Bundle
import android.view.View
import com.focuslock.app.databinding.ActivitySimpleGameBinding
import com.focuslock.app.games.CoinFlipGame
import com.focuslock.app.games.DiceGame
import com.focuslock.app.games.GameResult
import com.focuslock.app.games.QuickGame
import com.focuslock.app.games.playWithBet
import com.focuslock.app.restrict.RestrictionManager

class SimpleGameActivity : CasinoActivity() {

    companion object {
        const val EXTRA_GAME_ID = "extra_game_id"
        private const val SPIN_MS = 1100L
    }

    private lateinit var binding: ActivitySimpleGameBinding
    private lateinit var game: QuickGame
    private lateinit var side: Choices<Int>
    private var pending: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySimpleGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        game = if (intent.getStringExtra(EXTRA_GAME_ID) == DiceGame.id) DiceGame else CoinFlipGame
        binding.tvGameTitle.text = game.displayName
        binding.tvCoin.visibility = if (game == CoinFlipGame) View.VISIBLE else View.GONE
        binding.tvCoin.text = "?"
        binding.die.visibility = if (game == DiceGame) View.VISIBLE else View.GONE
        side = if (game == DiceGame) {
            binding.btnFirstSide.text = "Bajo (1-3)"
            binding.btnSecondSide.text = "Alto (4-6)"
            Choices(mapOf(binding.btnFirstSide to DiceGame.LOW, binding.btnSecondSide to DiceGame.HIGH), DiceGame.HIGH)
        } else {
            binding.btnFirstSide.text = "Cara"
            binding.btnSecondSide.text = "Cruz"
            Choices(
                mapOf(binding.btnFirstSide to CoinFlipGame.HEADS, binding.btnSecondSide to CoinFlipGame.TAILS),
                CoinFlipGame.HEADS
            )
        }
        bindSoundToggle(binding.btnSound)
        binding.btnExit.setOnClickListener { finish() }
        ready()
    }

    override fun onDestroy() {
        pending?.let(binding.root::removeCallbacks)
        super.onDestroy()
    }

    private fun ready() {
        binding.tvBalance.text = "Saldo: ${formatTime(RestrictionManager.balanceMillis())}"
        binding.bet.bind(::play)
    }

    private fun play(stake: Int) {
        // Settled before the animation starts, so leaving mid-spin changes nothing.
        val result = game.playWithBet(stake, side.selected) ?: return ready()
        audio.play(CasinoAudio.Effect.CHIP)
        binding.tvResult.text = ""
        setBetsEnabled(false)
        if (game == DiceGame) rollDie() else spinCoin()
        pending = Runnable { land(result, stake) }
        binding.root.postDelayed(pending, SPIN_MS)
    }

    private fun spinCoin() {
        binding.tvCoin.text = ""
        binding.tvCoin.rotationY = 0f
        binding.tvCoin.animate().rotationY(1440f).setDuration(SPIN_MS)
    }

    private fun rollDie() {
        binding.die.rotation = 0f
        binding.die.animate().rotation(720f).setDuration(SPIN_MS)
        repeat((SPIN_MS / 100).toInt()) { step ->
            binding.die.postDelayed({ binding.die.face = 1 + (step * 5) % 6 }, step * 100L)
        }
    }

    private fun land(result: GameResult, stake: Int) {
        if (game == DiceGame) {
            binding.die.face = result.face
        } else {
            binding.tvCoin.text = if (result.face == CoinFlipGame.HEADS) "Cara" else "Cruz"
        }
        val outcome = if (result.won) "Ganas $stake min" else "Pierdes $stake min"
        binding.tvResult.text = "${result.detail}\n$outcome"
        audio.play(if (result.won) CasinoAudio.Effect.WIN else CasinoAudio.Effect.LOSE)
        setSidesEnabled(true)
        ready()
    }

    private fun setSidesEnabled(enabled: Boolean) {
        binding.btnFirstSide.isEnabled = enabled
        binding.btnSecondSide.isEnabled = enabled
    }

    private fun setBetsEnabled(enabled: Boolean) = with(binding.bet) {
        setSidesEnabled(enabled)
        listOf(btnBet1, btnBet5, btnBet10, btnBetAll).forEach {
            it.isEnabled = enabled
            it.alpha = if (enabled) 1f else 0.35f
        }
    }
}
