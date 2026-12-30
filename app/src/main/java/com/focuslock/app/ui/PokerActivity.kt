package com.focuslock.app.ui

import android.os.Bundle
import android.view.View
import androidx.lifecycle.ViewModelProvider
import com.focuslock.app.databinding.ActivityPokerBinding
import com.focuslock.app.games.PokerHand
import com.focuslock.app.games.PokerRound

class PokerActivity : BettingActivity() {

    private lateinit var binding: ActivityPokerBinding
    private lateinit var model: PokerViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPokerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        model = ViewModelProvider(this)[PokerViewModel::class.java]

        binding.tvPaytable.text = PokerHand.values().filter { it.pays > 0 }
            .joinToString("\n") { "${it.label}  ×${it.pays}" }
        bindSoundToggle(binding.btnSound)
        binding.btnDraw.setOnClickListener { draw() }
        binding.btnAgain.setOnClickListener {
            model.round = null
            model.held.clear()
            render()
        }
        guardExit(binding.btnExit) { model.round?.takeIf { it.game.result == null }?.bet }
        render()
    }

    private fun draw() {
        val round = model.round ?: return
        if (round.game.result != null) return
        round.draw(model.held)
        val changed = (0 until 5).toSet() - model.held
        render(changed)
        // The outcome waits for the new cards.
        val hand = round.game.result!!
        binding.tvResult.text = ""
        binding.btnAgain.visibility = View.INVISIBLE
        afterAnimation(binding.root, binding.bet, changed.size * DEAL_GAP_MS + 260L) {
            binding.tvResult.text = "${hand.label}\n${outcome(round.bet, hand.pays.toDouble())}"
            showBalance(binding.tvBalance)
            binding.btnAgain.visibility = View.VISIBLE
        }
    }

    private fun render(changed: Set<Int> = emptySet()) {
        val round = model.round
        val finished = round?.game?.result != null
        showBalance(binding.tvBalance)
        binding.bet.root.visibility = if (round == null) View.VISIBLE else View.GONE
        binding.btnDraw.visibility = if (round != null && !finished) View.VISIBLE else View.GONE
        binding.btnAgain.visibility = if (finished) View.VISIBLE else View.GONE
        binding.tvHint.text = when {
            round == null -> "Elige apuesta para repartir. Salir a media mano la pierde."
            !finished -> "Toca las cartas que quieras guardar."
            else -> ""
        }
        binding.tvResult.text = round?.game?.result?.label.orEmpty()
        if (round == null) {
            binding.bet.bind { stake ->
                model.round = PokerRound.deal(stake)
                audio.play(CasinoAudio.Effect.CHIP)
                render(changed = (0 until 5).toSet())
            }
        }
        showHand(changed)
    }

    private fun showHand(changed: Set<Int>) {
        binding.cardsHand.removeAllViews()
        val game = model.round?.game
        val lift = 14 * resources.displayMetrics.density
        var order = 0
        repeat(5) { index ->
            val card = cardView(width = 60, height = 92)
            card.showCard(game?.hand?.get(index))
            val held = index in model.held
            card.translationY = if (held) -lift else 0f
            if (held) card.contentDescription = "${card.contentDescription}, guardada"
            if (game != null && game.result == null) {
                card.setOnClickListener {
                    if (!model.held.remove(index)) model.held.add(index)
                    showHand(emptySet())
                }
            }
            binding.cardsHand.addView(card)
            if (index in changed) card.deal(order++ * DEAL_GAP_MS) { audio.play(CasinoAudio.Effect.CARD) }
        }
    }

    private companion object {
        const val DEAL_GAP_MS = 140L
    }
}
