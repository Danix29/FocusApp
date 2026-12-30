package com.focuslock.app.ui

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.focuslock.app.R
import com.focuslock.app.databinding.ActivityBlackjackBinding
import com.focuslock.app.games.BlackjackRound
import com.focuslock.app.games.Card
import com.focuslock.app.restrict.RestrictionManager

class BlackjackActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBlackjackBinding
    private lateinit var model: BlackjackViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBlackjackBinding.inflate(layoutInflater)
        setContentView(binding.root)
        model = ViewModelProvider(this)[BlackjackViewModel::class.java]

        binding.btnHit.setOnClickListener { model.round?.hit(); render() }
        binding.btnStand.setOnClickListener { model.round?.stand(); render() }
        binding.btnAgain.setOnClickListener { model.round = null; render() }
        binding.btnExit.setOnClickListener { finish() }
        render()
    }

    private fun render() {
        val round = model.round
        binding.tvBalance.text = "Saldo: ${formatTime(RestrictionManager.balanceMillis())}" +
            (round?.let { "  ·  Apuesta: ${it.bet} min" } ?: "")
        binding.panelBet.visibility = if (round == null) View.VISIBLE else View.GONE
        binding.panelTable.visibility = if (round == null) View.GONE else View.VISIBLE
        if (round == null) {
            binding.bet.bind { stake ->
                model.round = BlackjackRound.deal(stake)
                render()
            }
            return
        }

        val game = round.game
        val dealer = game.visibleDealerHand
        showCards(binding.cardsDealer, dealer, hidden = game.dealerHand.size - dealer.size)
        showCards(binding.cardsPlayer, game.playerHand, hidden = 0)
        binding.tvDealerTotal.text = "Total: ${game.handValue(dealer)}" + if (game.finished) "" else " + ?"
        binding.tvPlayerTotal.text = "Total: ${game.handValue(game.playerHand)}"
        binding.tvResult.text = game.resultText
        binding.tvResult.visibility = if (game.finished) View.VISIBLE else View.GONE
        binding.btnAgain.visibility = if (game.finished) View.VISIBLE else View.GONE
        binding.btnHit.visibility = if (game.finished) View.GONE else View.VISIBLE
        binding.btnStand.visibility = binding.btnHit.visibility
    }

    private fun showCards(container: LinearLayout, cards: List<Card>, hidden: Int) {
        container.removeAllViews()
        cards.forEach { card ->
            val red = card.suit == "♥" || card.suit == "♦"
            val color = getColor(if (red) R.color.cardRed else R.color.cardBlack)
            container.addView(cardView("${card.label}\n${card.suit}", color, R.drawable.card_face, card.display()))
        }
        repeat(hidden) {
            container.addView(cardView("", 0, R.drawable.card_back, "Carta boca abajo"))
        }
    }

    private fun cardView(face: String, color: Int, background: Int, description: String): TextView {
        val density = resources.displayMetrics.density
        return TextView(this).apply {
            text = face
            setTextColor(color)
            textSize = 24f
            gravity = Gravity.CENTER
            setBackgroundResource(background)
            contentDescription = description
            layoutParams = LinearLayout.LayoutParams((64 * density).toInt(), (92 * density).toInt()).apply {
                marginEnd = (8 * density).toInt()
            }
        }
    }
}
