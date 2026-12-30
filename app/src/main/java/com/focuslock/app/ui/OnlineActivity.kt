package com.focuslock.app.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputFilter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.focuslock.app.R
import com.focuslock.app.online.Account
import com.focuslock.app.online.Duel
import com.focuslock.app.online.Friend
import com.focuslock.app.online.Online
import com.focuslock.app.online.OnlineClient
import com.focuslock.app.online.OnlineException
import com.focuslock.app.online.PrefsOnlineStore
import com.focuslock.app.online.Snapshot
import com.focuslock.app.online.TableSummary
import com.focuslock.app.restrict.RestrictionManager
import com.focuslock.app.update.DOWNLOAD_URL

/** Friends, challenges and tables. */
class OnlineActivity : AppCompatActivity() {

    private lateinit var store: PrefsOnlineStore
    private lateinit var content: LinearLayout
    private lateinit var lists: LinearLayout
    private var stake = 1
    private var busy = false
    private val handler = Handler(Looper.getMainLooper())
    private val poll = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, POLL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = PrefsOnlineStore(this)
        content = column()
        setContentView(page(content))
        build()
    }

    override fun onResume() {
        super.onResume()
        handler.post(poll)
    }

    override fun onPause() {
        handler.removeCallbacks(poll)
        super.onPause()
    }

    private fun build() {
        content.removeAllViews()
        content.label("Amigos", 34f, R.attr.flHighlight, title = true)
        lists = column()
        val account = store.account
        if (account == null) buildRegistration() else buildProfile(account)
        content.action("Salir", secondary = true) { finish() }
    }

    private fun buildRegistration() {
        content.label("Elige un apodo para retar a tus amigos. Sin email ni contraseña.")
        content.label(
            "Al crearlo, el apodo, tus apuestas y sus resultados se guardan en el servidor de FocusLock.",
            14f, R.attr.flTextSoft
        )
        val nickname = field("Apodo", 20)
        content.action("Crear mi perfil") {
            request({ it.register(nickname.text.toString()) }) { account ->
                store.account = account
                build()
                refresh()
            }
        }
    }

    private fun buildProfile(account: Account) {
        content.label("${account.nickname}, tu código es ${account.friendCode}", 18f)
        content.action("Enviar mi código", secondary = true) {
            val text = "Añádeme en FocusLock con el código ${account.friendCode}. Descárgala: $DOWNLOAD_URL"
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            startActivity(Intent.createChooser(send, null))
        }
        val code = field("Código de tu amigo", 8)
        content.action("Añadir amigo", secondary = true) {
            request({ it.addFriend(account, code.text.toString()) }) {
                code.text.clear()
                refresh()
            }
        }

        content.label("Minutos que apuestas", 18f, title = true)
        val row = LinearLayout(this).apply { isBaselineAligned = false }
        val chips = STAKES.associateBy { minutes ->
            val cell = column()
            val button: Button = cell.action("$minutes", secondary = true) {}
            row.addView(cell, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            button
        }
        content.addView(row)
        val choices = Choices(chips, stake)
        chips.forEach { (button, minutes) ->
            button.setOnClickListener {
                choices.select(minutes)
                stake = minutes
            }
        }
        content.addView(lists)
    }

    private fun refresh() {
        Online.sync(this, onError = { showOffline(it) }) { if (!isDestroyed) show(it) }
    }

    private fun showOffline(error: OnlineException) {
        if (isDestroyed) return
        lists.removeAllViews()
        lists.label(Online.message(error), color = R.attr.flWarning)
    }

    private fun show(snapshot: Snapshot) {
        val account = store.account ?: return
        lists.removeAllViews()
        lists.label("Saldo: ${formatTime(RestrictionManager.balanceMillis())}", 18f, R.attr.flHighlight)
        lists.action("Abrir mesa de blackjack") {
            bet { client -> client.createTable(account, stake).also { openTable(it) } }
        }
        snapshot.tables.forEach { showTable(account, it) }

        lists.label("Retos", 22f, R.attr.flHighlight, title = true)
        if (snapshot.duels.isEmpty()) lists.label("Aún no hay retos.", color = R.attr.flTextSoft)
        snapshot.duels.forEach { showDuel(account, it) }

        lists.label("Tus amigos", 22f, R.attr.flHighlight, title = true)
        if (snapshot.friends.isEmpty()) {
            lists.label("Envía tu código o escribe el de un amigo.", color = R.attr.flTextSoft)
        }
        snapshot.friends.forEach { showFriend(account, it) }
    }

    private fun showFriend(account: Account, friend: Friend) {
        lists.label("Retar a ${friend.nickname}", 18f)
        val challenge = { game: String -> { bet { it.createDuel(account, friend.id, game, stake) } } }
        lists.actions("Moneda" to challenge("coin"), "Dados" to challenge("dice"), "Carta alta" to challenge("card"))
    }

    private fun showTable(account: Account, table: TableSummary) {
        lists.label("Mesa de ${table.host}: ${table.stake} min, ${table.players}/4 jugadores", 16f)
        if (table.seated) {
            lists.action("Volver a la mesa", secondary = true) { openTable(table.id) }
        } else {
            lists.action("Sentarme (${table.stake} min)", secondary = true) {
                bet(table.stake) { it.joinTable(account, table.id); openTable(table.id) }
            }
        }
    }

    private fun showDuel(account: Account, duel: Duel) {
        val game = when (duel.game) {
            "coin" -> "Moneda"
            "dice" -> "Dados"
            else -> "Carta alta"
        }
        val title = "$game contra ${duel.rival}, ${duel.stake} min"
        if (duel.status != "pending") {
            lists.label("$title\n${outcome(account, duel)}", 15f, R.attr.flTextMuted)
            return
        }
        lists.label(title)
        if (duel.mine) {
            // The challenger wins the coin flip on heads, so say so before anyone plays.
            if (duel.game == "coin") lists.label("Tú vas a cara", 14f, R.attr.flTextSoft)
            lists.label("Esperando respuesta", 14f, R.attr.flTextSoft)
            lists.action("Cancelar reto", secondary = true) { request({ it.cancelDuel(account, duel.id) }) { refresh() } }
        } else {
            if (duel.game == "coin") lists.label("Tú vas a cruz", 14f, R.attr.flTextSoft)
            lists.actions(
                "Aceptar" to { bet(duel.stake) { it.answerDuel(account, duel.id, true) } },
                "Rechazar" to { request({ it.answerDuel(account, duel.id, false) }) { refresh() } }
            )
        }
    }

    private fun outcome(account: Account, duel: Duel): String = when {
        duel.status == "declined" -> "Rechazado"
        duel.status == "cancelled" -> "Cancelado"
        duel.status == "expired" -> "Caducado, apuesta devuelta"
        duel.winner == null -> "${duel.detail}. Empate, apuestas devueltas"
        duel.winner == account.id -> "${duel.detail}. Ganas ${2 * duel.stake} min"
        else -> "${duel.detail}. Pierdes"
    }

    private fun openTable(id: String) {
        runOnUiThread {
            startActivity(Intent(this, TableActivity::class.java).putExtra(TableActivity.EXTRA_TABLE_ID, id))
        }
    }

    /** Syncs first, so the balance checked is the real one, then applies the new stake. */
    private fun bet(minutes: Int = stake, call: (OnlineClient) -> Unit) {
        Online.sync(this, onError = ::toast) {
            if (RestrictionManager.balanceMinutes() < minutes) {
                toast("No tienes saldo para apostar $minutes min")
            } else {
                request(call) { refresh() }
            }
        }
    }

    private fun <T> request(call: (OnlineClient) -> T, onSuccess: (T) -> Unit) {
        // Ignores double taps while a request is in flight.
        if (busy) return
        busy = true
        Online.run(call, onError = { busy = false; toast(it); refresh() }) {
            busy = false
            if (!isDestroyed) onSuccess(it)
        }
    }

    private fun field(hint: String, maxLength: Int) = EditText(this).also {
        it.hint = hint
        it.filters = arrayOf(InputFilter.LengthFilter(maxLength))
        it.isSingleLine = true
        content.addView(it, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)))
    }

    private fun toast(error: OnlineException) = toast(Online.message(error))

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private companion object {
        const val POLL_MS = 5_000L
        val STAKES = listOf(1, 5, 10, 15)
    }
}
