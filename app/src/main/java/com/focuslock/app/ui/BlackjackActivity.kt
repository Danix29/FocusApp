package com.focuslock.app.ui

import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import com.focuslock.app.R
import com.focuslock.app.databinding.ActivityBlackjackBinding
import com.focuslock.app.games.BlackjackGame
import com.focuslock.app.games.BlackjackRound
import com.focuslock.app.games.Card
import com.focuslock.app.restrict.RestrictionManager

class BlackjackActivity : CasinoActivity() {

    private lateinit var binding: ActivityBlackjackBinding
    private lateinit var model: BlackjackViewModel
    private var reveal: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBlackjackBinding.inflate(layoutInflater)
        setContentView(binding.root)
        model = ViewModelProvider(this)[BlackjackViewModel::class.java]

        bindSoundToggle(binding.btnSound)
        binding.btnHit.setOnClickListener { model.round?.hit(); render() }
        binding.btnStand.setOnClickListener { model.round?.stand(); render() }
        binding.btnAgain.setOnClickListener {
            model.round = null
            binding.cardsDealer.removeAllViews()
            binding.cardsPlayer.removeAllViews()
            render()
        }
        binding.btnExit.setOnClickListener { finish() }
        render()
    }

    override fun onDestroy() {
        reveal?.let(binding.root::removeCallbacks)
        super.onDestroy()
    }

    private fun render() {
        val round = model.round
        binding.panelBet.visibility = if (round == null) View.VISIBLE else View.GONE
        binding.panelTable.visibility = if (round == null) View.GONE else View.VISIBLE
        if (round == null) showBetting() else showTable(round)
    }

    private fun showBetting() {
        binding.tvBalance.text = "Saldo: ${formatTime(RestrictionManager.balanceMillis())}"
        binding.bet.bind { stake ->
            model.round = BlackjackRound.deal(stake)
            model.announced = false
            audio.play(CasinoAudio.Effect.CHIP)
            render()
        }
    }

    private fun showTable(round: BlackjackRound) {
        val game = round.game
        val dealer = game.visibleDealerHand
        val hidden = game.dealerHand.size - dealer.size

        setControls(enabled = false, finished = false)
        binding.tvBalance.text = "Apuesta: ${round.bet} min"
        binding.tvResult.text = ""
        val moves = animate(binding.cardsPlayer, game.playerHand, START_MS) +
            animate(binding.cardsDealer, dealer + List(hidden) { null }, START_MS + STEP_MS / 2)

        // Totals and outcome wait for the cards, so they do not spoil the reveal.
        reveal?.let(binding.root::removeCallbacks)
        reveal = Runnable { showOutcome(game, round.bet) }
        binding.root.postDelayed(reveal, START_MS + moves * STEP_MS)
    }

    private fun showOutcome(game: BlackjackGame, bet: Int) {
        val dealer = game.visibleDealerHand
        binding.tvDealerTotal.text = "Total: ${game.handValue(dealer)}" + if (game.finished) "" else " + ?"
        binding.tvPlayerTotal.text = "Total: ${game.handValue(game.playerHand)}"
        setControls(enabled = true, finished = game.finished)
        if (!game.finished) return

        binding.tvBalance.text = "Apuesta: $bet min · Saldo: ${formatTime(RestrictionManager.balanceMillis())}"
        binding.tvResult.text = game.resultText
        if (!model.announced) {
            model.announced = true
            audio.play(if (game.playerWon) CasinoAudio.Effect.WIN else CasinoAudio.Effect.LOSE)
        }
    }

    private fun setControls(enabled: Boolean, finished: Boolean) {
        val playing = if (finished) View.GONE else View.VISIBLE
        binding.btnHit.visibility = playing
        binding.btnStand.visibility = playing
        binding.btnHit.isEnabled = enabled
        binding.btnStand.isEnabled = enabled
        binding.btnAgain.visibility = if (finished) View.VISIBLE else View.GONE
    }

    /** @return how many cards moved. A null card is face down. */
    private fun animate(row: LinearLayout, cards: List<Card?>, startMs: Long): Int {
        val shown = (0 until row.childCount).map { row.getChildAt(it).tag as String? }
        val changes = cardChanges(shown, cards.map { it?.display() })
        val density = resources.displayMetrics.density
        changes.forEachIndexed { order, change ->
            val delay = startMs + order * STEP_MS
            when (change) {
                is CardChange.Deal -> {
                    val view = cardView().also { show(it, cards[change.index]) }
                    row.addView(view)
                    view.alpha = 0f
                    view.translationX = 160 * density
                    view.translationY = -120 * density
                    view.rotation = 25f
                    view.animate().alpha(1f).translationX(0f).translationY(0f).rotation(0f)
                        .setStartDelay(delay).setDuration(DEAL_MS)
                        .withStartAction { audio.play(CasinoAudio.Effect.CARD) }
                }
                is CardChange.Flip -> {
                    val view = row.getChildAt(change.index) as TextView
                    val card = cards[change.index]
                    view.tag = card?.display()
                    view.animate().rotationY(90f).setStartDelay(delay).setDuration(DEAL_MS / 2)
                        .withEndAction {
                            show(view, card)
                            audio.play(CasinoAudio.Effect.CARD)
                            view.rotationY = -90f
                            view.animate().rotationY(0f).setStartDelay(0).setDuration(DEAL_MS / 2)
                        }
                }
            }
        }
        return changes.size
    }

    private fun cardView(): TextView {
        val density = resources.displayMetrics.density
        return TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 28f
            typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD)
            elevation = 4 * density
            layoutParams = LinearLayout.LayoutParams((72 * density).toInt(), (104 * density).toInt()).apply {
                marginEnd = (8 * density).toInt()
            }
        }
    }

    private fun show(view: TextView, card: Card?) {
        view.tag = card?.display()
        view.setBackgroundResource(if (card == null) R.drawable.card_back else R.drawable.card_face)
        view.contentDescription = card?.display() ?: "Carta boca abajo"
        if (card == null) {
            view.text = ""
            return
        }
        val red = card.suit == "♥" || card.suit == "♦"
        view.setTextColor(getColor(if (red) R.color.cardRed else R.color.cardBlack))
        // U+FE0E keeps the suit as text so it takes the colour instead of an emoji.
        val face = SpannableString("${card.label}\n${card.suit}\uFE0E")
        face.setSpan(RelativeSizeSpan(1.3f), card.label.length + 1, face.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        view.text = face
    }

    private companion object {
        const val START_MS = 150L
        const val STEP_MS = 320L
        const val DEAL_MS = 260L
    }
}
