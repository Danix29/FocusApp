package com.focuslock.app.online

import android.content.Context
import com.focuslock.app.restrict.RestrictionManager

interface OnlineStore {
    var account: Account?
    var lastLedgerId: Long
}

/** Applies the server's entries this phone has not seen yet. */
fun applyLedger(entries: List<LedgerEntry>, store: OnlineStore) {
    entries.sortedBy { it.id }.filter { it.id > store.lastLedgerId }.forEach {
        RestrictionManager.applyOnline(it.amount)
        store.lastLedgerId = it.id
    }
}

class PrefsOnlineStore(context: Context) : OnlineStore {
    private val prefs = context.applicationContext.getSharedPreferences("online", Context.MODE_PRIVATE)

    override var account: Account?
        get() {
            val id = prefs.getString("id", null) ?: return null
            return Account(
                id, prefs.getString("secret", "")!!,
                prefs.getString("friend_code", "")!!, prefs.getString("nickname", "")!!
            )
        }
        set(value) = prefs.edit()
            .putString("id", value?.id).putString("secret", value?.secret)
            .putString("friend_code", value?.friendCode).putString("nickname", value?.nickname)
            .apply()

    override var lastLedgerId: Long
        get() = prefs.getLong("last_ledger_id", 0L)
        set(value) = prefs.edit().putLong("last_ledger_id", value).apply()
}
