package com.focuslock.app.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.focuslock.app.databinding.ActivityBlackjackBinding
import com.focuslock.app.games.BlackjackGame
import com.focuslock.app.games.BlackjackRound

class BlackjackActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBlackjackBinding
    private lateinit var round: BlackjackRound
    private val game: BlackjackGame get() = round.game

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBlackjackBinding.inflate(layoutInflater)
        setContentView(binding.root)

        round = ViewModelProvider(this)[BlackjackViewModel::class.java].round ?: return finish()

        binding.btnHit.setOnClickListener { round.hit(); render() }
        binding.btnStand.setOnClickListener { round.stand(); render() }
        binding.btnContinue.setOnClickListener { finish() }

        render()
    }

    private fun render() {
        binding.tvDealerHand.text = game.dealerHand.joinToString(" ") { it.display() }
        binding.tvPlayerHand.text = game.playerHand.joinToString(" ") { it.display() }
        binding.tvDealerTotal.text = "Total: ${game.handValue(game.dealerHand)}"
        binding.tvPlayerTotal.text = "Total: ${game.handValue(game.playerHand)}"

        if (game.finished) {
            binding.tvResult.text = game.resultText
            binding.tvResult.visibility = android.view.View.VISIBLE
            binding.btnHit.isEnabled = false
            binding.btnStand.isEnabled = false
            binding.btnContinue.visibility = android.view.View.VISIBLE
        }
    }
}
