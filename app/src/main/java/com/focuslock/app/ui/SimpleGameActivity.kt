package com.focuslock.app.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.focuslock.app.databinding.ActivitySimpleGameBinding
import com.focuslock.app.games.CoinFlipGame
import com.focuslock.app.games.DiceGame
import com.focuslock.app.games.QuickGame
import com.focuslock.app.games.playWithBet
import com.focuslock.app.restrict.RestrictionManager

class SimpleGameActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_GAME_ID = "extra_game_id"
    }

    private lateinit var binding: ActivitySimpleGameBinding
    private lateinit var game: QuickGame

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySimpleGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        game = if (intent.getStringExtra(EXTRA_GAME_ID) == DiceGame.id) DiceGame else CoinFlipGame
        binding.tvGameTitle.text = game.displayName
        binding.btnExit.setOnClickListener { finish() }
        render()
    }

    private fun render() {
        binding.tvBalance.text = "Saldo: ${formatTime(RestrictionManager.balanceMillis())}"
        binding.bet.bind { stake ->
            val result = game.playWithBet(stake) ?: return@bind render()
            val outcome = if (result.won) "Ganas $stake min" else "Pierdes $stake min"
            binding.tvResult.text = "${result.detail}\n$outcome"
            render()
        }
    }
}
