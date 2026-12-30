package com.focuslock.app.ui

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.Toast
import com.focuslock.app.R
import com.focuslock.app.online.Account
import com.focuslock.app.online.Online
import com.focuslock.app.online.OnlineClient
import com.focuslock.app.online.PrefsOnlineStore
import com.focuslock.app.online.Seat
import com.focuslock.app.online.TableState

/** A live blackjack table for two to four friends. The server deals and judges. */
class TableActivity : CasinoActivity() {

    companion object {
        const val EXTRA_TABLE_ID = "extra_table_id"
        private const val POLL_MS = 2_000L
    }

    private lateinit var account: Account
    private lateinit var tableId: String
    private lateinit var content: LinearLayout
    private lateinit var table: LinearLayout
    private var shown: TableState? = null
    private var finished = false
    private val handler = Handler(Looper.getMainLooper())
    private val poll = object : Runnable {
        override fun run() {
            refresh()
            if (!finished) handler.postDelayed(this, POLL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val saved = PrefsOnlineStore(this).account
        val id = intent.getStringExtra(EXTRA_TABLE_ID)
        if (saved == null || id == null) return finish()
        account = saved
        tableId = id

        content = column()
        setContentView(page(content))
        content.label("Mesa", 34f, R.attr.flHighlight, title = true)
        table = column()
        content.addView(table)
        bindSoundToggle(content.action("", secondary = true) {})
        content.action("Volver", secondary = true) { finish() }
    }

    override fun onResume() {
        super.onResume()
        handler.post(poll)
    }

    override fun onPause() {
        handler.removeCallbacks(poll)
        super.onPause()
    }

    private fun refresh() {
        Online.run({ it.tableState(account, tableId) }, onError = {
            if (!isDestroyed) {
                table.removeAllViews()
                table.label(Online.message(it), color = R.attr.flWarning)
                shown = null
            }
        }) { if (!isDestroyed) show(it) }
    }

    private fun show(state: TableState) {
        // The countdown alone does not justify redrawing under the player's finger.
        if (state.copy(secondsLeft = 0) == shown?.copy(secondsLeft = 0)) return
        if (cardCount(state) > cardCount(shown)) audio.play(CasinoAudio.Effect.CARD)
        shown = state
        table.removeAllViews()
        table.label("Apuesta: ${state.stake} min cada uno", color = R.attr.flTextMuted)
        state.players.forEach { showSeat(state, it) }

        when (state.status) {
            "waiting" -> {
                table.label("Esperando jugadores: ${state.players.size}/4")
                if (state.host == account.id) table.action("Empezar") { send { it.startTable(account, tableId) } }
                table.action("Levantarme y recuperar la apuesta", secondary = true) {
                    send(thenClose = true) { it.leaveTable(account, tableId) }
                }
            }
            "playing" -> if (state.turn == account.id) {
                table.label("Tu turno: tienes 30 segundos", 18f, R.attr.flHighlight)
                table.actions(
                    "Pedir" to { send { it.tableAction(account, tableId, "hit") } },
                    "Plantarme" to { send { it.tableAction(account, tableId, "stand") } }
                )
            } else {
                val name = state.players.firstOrNull { it.id == state.turn }?.nickname.orEmpty()
                table.label("Turno de $name")
            }
            "finished" -> {
                finished = true
                finishHand(state)
            }
            else -> {
                finished = true
                table.label("La mesa se ha cancelado. Apuestas devueltas.")
                Online.sync(this)
            }
        }
    }

    private fun finishHand(state: TableState) {
        val mine = state.players.first { it.id == account.id }.won
        val winners = state.players.filter { it.won > 0 }.joinToString(" y ") { it.nickname }
        val text = when {
            winners.isEmpty() -> "Todos se pasan. Apuestas devueltas."
            mine > 0 -> "Ganas $mine min"
            else -> "Gana $winners"
        }
        table.label(text, 22f, R.attr.flHighlight, title = true)
        if (mine > 0) audio.play(CasinoAudio.Effect.WIN) else audio.play(CasinoAudio.Effect.LOSE)
        Online.sync(this)
    }

    private fun showSeat(state: TableState, seat: Seat) {
        val name = if (seat.id == account.id) "Tú" else seat.nickname
        val total = seat.total?.takeIf { seat.cards.isNotEmpty() }?.let { if (it > 21) ": $it, se pasa" else ": $it" }.orEmpty()
        table.label("$name$total", 18f, if (seat.id == state.turn) R.attr.flHighlight else R.attr.flText)
        val row = LinearLayout(this).apply {
            isBaselineAligned = false
            gravity = android.view.Gravity.CENTER
        }
        seat.cards.forEach { card -> row.addView(cardView(56, 80).also { it.showCard(card) }) }
        repeat(seat.hidden) { row.addView(cardView(56, 80).also { it.showCard(null) }) }
        table.addView(row)
    }

    private fun cardCount(state: TableState?) = state?.players?.sumOf { it.cards.size + it.hidden } ?: 0

    private fun send(thenClose: Boolean = false, call: (OnlineClient) -> Unit) {
        Online.run(call, onError = {
            Toast.makeText(this, Online.message(it), Toast.LENGTH_SHORT).show()
            shown = null
            refresh()
        }) {
            if (thenClose) {
                Online.sync(this)
                finish()
            } else {
                refresh()
            }
        }
    }
}
