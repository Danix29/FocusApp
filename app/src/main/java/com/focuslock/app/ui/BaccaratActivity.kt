package com.focuslock.app.ui

import android.os.Bundle
import android.widget.LinearLayout
import com.focuslock.app.databinding.ActivityBaccaratBinding
import com.focuslock.app.games.Baccarat
import com.focuslock.app.games.BaccaratSide
import com.focuslock.app.games.Card
import com.focuslock.app.games.playBaccarat

class BaccaratActivity : BettingActivity() {

    private lateinit var binding: ActivityBaccaratBinding
    private lateinit var choices: Choices<BaccaratSide>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBaccaratBinding.inflate(layoutInflater)
        setContentView(binding.root)

        choices = Choices(
            mapOf(
                binding.btnPlayer to BaccaratSide.PLAYER,
                binding.btnBanker to BaccaratSide.BANKER,
                binding.btnTie to BaccaratSide.TIE
            ),
            BaccaratSide.PLAYER
        )
        bindSoundToggle(binding.btnSound)
        binding.btnExit.setOnClickListener { finish() }
        ready()
    }

    private fun ready() {
        showBalance(binding.tvBalance)
        binding.bet.bind(::play)
    }

    private fun play(stake: Int) {
        val result = playBaccarat(stake, choices.selected) ?: return ready()
        audio.play(CasinoAudio.Effect.CHIP)
        binding.tvResult.text = ""
        binding.tvPlayerTotal.text = ""
        binding.tvBankerTotal.text = ""
        val deal = result.deal
        deal(binding.cardsPlayer, deal.player, 0)
        deal(binding.cardsBanker, deal.banker, 1)
        afterAnimation(binding.root, binding.bet, STEP_MS * 7) {
            binding.tvPlayerTotal.text = "Total: ${Baccarat.total(deal.player)}"
            binding.tvBankerTotal.text = "Total: ${Baccarat.total(deal.banker)}"
            val winner = if (deal.winner == BaccaratSide.TIE) "Empate" else "Gana ${deal.winner.label.lowercase()}"
            binding.tvResult.text = "$winner\n${outcome(stake, result.multiplier)}"
            ready()
        }
    }

    /** Alternates hands: [turn] is 0 for the one dealt first. */
    private fun deal(row: LinearLayout, cards: List<Card>, turn: Int) {
        row.removeAllViews()
        cards.forEachIndexed { index, card ->
            val view = cardView()
            view.showCard(card)
            row.addView(view)
            view.deal((index * 2 + turn) * STEP_MS) { audio.play(CasinoAudio.Effect.CARD) }
        }
    }

    private companion object {
        const val STEP_MS = 280L
    }
}
