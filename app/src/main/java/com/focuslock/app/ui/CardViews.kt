package com.focuslock.app.ui

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.focuslock.app.R
import com.focuslock.app.games.Card

/** An empty playing card of [width] by [height] dp. */
fun Context.cardView(width: Int = 72, height: Int = 104): TextView {
    val density = resources.displayMetrics.density
    return TextView(this).apply {
        gravity = Gravity.CENTER
        textSize = if (width < 72) 22f else 28f
        typeface = Typeface.create("serif", Typeface.BOLD)
        elevation = 4 * density
        layoutParams = LinearLayout.LayoutParams((width * density).toInt(), (height * density).toInt()).apply {
            marginEnd = ((if (width < 72) 4 else 8) * density).toInt()
        }
    }
}

/** A null card is face down. */
fun TextView.showCard(card: Card?) {
    tag = card?.display()
    setBackgroundResource(if (card == null) R.drawable.card_back else R.drawable.card_face)
    contentDescription = card?.display() ?: "Carta boca abajo"
    if (card == null) {
        text = ""
        return
    }
    val red = card.suit == "♥" || card.suit == "♦"
    setTextColor(context.getColor(if (red) R.color.cardRed else R.color.cardBlack))
    // U+FE0E keeps the suit as text so it takes the colour instead of an emoji.
    val face = SpannableString("${card.label}\n${card.suit}\uFE0E")
    face.setSpan(RelativeSizeSpan(1.3f), card.label.length + 1, face.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    text = face
}

/** Slides the card in from the deck. */
fun TextView.deal(delayMs: Long, onStart: () -> Unit) {
    val density = resources.displayMetrics.density
    alpha = 0f
    translationX = 160 * density
    translationY = -120 * density
    rotation = 25f
    animate().alpha(1f).translationX(0f).translationY(0f).rotation(0f)
        .setStartDelay(delayMs).setDuration(260L).withStartAction(onStart)
}
