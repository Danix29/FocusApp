package com.focuslock.app.online

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.focuslock.app.BuildConfig
import java.util.concurrent.Executors

/** Runs server calls off the main thread, one at a time, and delivers results on it. */
object Online {

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    val client = OnlineClient.over(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_KEY)

    fun <T> run(call: (OnlineClient) -> T, onError: (OnlineException) -> Unit = {}, onSuccess: (T) -> Unit) {
        executor.execute {
            try {
                val result = call(client)
                main.post { onSuccess(result) }
            } catch (e: OnlineException) {
                Log.w("Online", "Request failed: ${e.code}", e)
                main.post { onError(e) }
            }
        }
    }

    /** Fetches the server state and applies any stake or payout this phone owes or is owed. */
    fun sync(context: Context, onError: (OnlineException) -> Unit = {}, onSuccess: (Snapshot) -> Unit = {}) {
        val store = PrefsOnlineStore(context)
        val account = store.account ?: return
        run({ it.sync(account, store.lastLedgerId) }, onError) {
            applyLedger(it.ledger, store)
            onSuccess(it)
        }
    }

    fun message(error: OnlineException): String = when (error.code) {
        "network" -> "Sin conexión con el servidor. Inténtalo de nuevo."
        "unknown_code" -> "No hay nadie con ese código."
        "bad_nickname" -> "El apodo debe tener entre 2 y 20 letras."
        "not_available" -> "Eso ya no está disponible."
        "not_your_turn" -> "No es tu turno."
        "need_players" -> "Hace falta al menos otro jugador."
        "table_full" -> "La mesa está llena."
        "too_many_pending" -> "Tienes demasiados retos sin responder."
        else -> "El servidor ha rechazado la petición (${error.code})."
    }
}
