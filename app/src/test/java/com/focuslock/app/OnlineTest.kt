package com.focuslock.app

import com.focuslock.app.games.Card
import com.focuslock.app.online.LedgerEntry
import com.focuslock.app.online.OnlineClient
import com.focuslock.app.online.OnlineException
import com.focuslock.app.online.OnlineStore
import com.focuslock.app.online.Account
import com.focuslock.app.online.applyLedger
import com.focuslock.app.online.parseCard
import com.focuslock.app.restrict.RestrictionManager
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

private class FakeOnlineStore : OnlineStore {
    override var account: Account? = null
    override var lastLedgerId = 0L
}

class OnlineTest {

    private val account = Account("id-1", "secret-1", "ABCD1234", "Ana")

    @Test
    fun `ledger entries are applied exactly once`() {
        Harness()
        val store = FakeOnlineStore()
        val entries = listOf(LedgerEntry(1, -5), LedgerEntry(2, 10))

        applyLedger(entries, store)
        applyLedger(entries, store)

        assertEquals(minutes(35), RestrictionManager.balanceMillis())
        assertEquals(2L, store.lastLedgerId)
    }

    @Test
    fun `a stake cannot leave a negative balance and winnings respect the cap`() {
        Harness()
        val store = FakeOnlineStore()

        applyLedger(listOf(LedgerEntry(1, -60)), store)
        assertEquals(0L, RestrictionManager.balanceMillis())

        applyLedger(listOf(LedgerEntry(2, 500)), store)
        assertEquals(minutes(120), RestrictionManager.balanceMillis())
    }

    @Test
    fun `sync sends the credentials and reads the answer`() {
        var sent: Pair<String, JSONObject>? = null
        val client = OnlineClient { function, body ->
            sent = function to body
            200 to """{"friends":[{"id":"f1","nickname":"Berto"}],
                "duels":[{"id":"d1","game":"dice","stake":5,"status":"pending","detail":"","winner":null,"mine":false,"rival":"Berto"}],
                "tables":[{"id":"t1","stake":2,"status":"waiting","host":"Berto","seated":false,"players":1}],
                "ledger":[{"id":7,"amount":-5}]}"""
        }

        val snapshot = client.sync(account, after = 6)

        assertEquals("sync", sent!!.first)
        assertEquals("secret-1", sent!!.second.getString("p_secret"))
        assertEquals(6, sent!!.second.getInt("p_after"))
        assertEquals("Berto", snapshot.friends.single().nickname)
        assertNull(snapshot.duels.single().winner)
        assertEquals(1, snapshot.tables.single().players)
        assertEquals(listOf(LedgerEntry(7, -5)), snapshot.ledger)
    }

    @Test
    fun `server errors surface their code`() {
        val client = OnlineClient { _, _ -> 400 to """{"code":"P0001","message":"not_friends"}""" }

        val error = assertThrows(OnlineException::class.java) { client.sync(account, 0) }

        assertEquals("not_friends", error.code)
    }

    @Test
    fun `table state keeps rivals' cards hidden`() {
        val client = OnlineClient { _, _ ->
            200 to """{"status":"playing","stake":2,"host":"id-1","turn":"id-1","seconds_left":20,"players":[
                {"id":"id-1","nickname":"Ana","won":0,"done":false,"total":12,"hidden":0,"cards":["10♠","2♥"]},
                {"id":"f1","nickname":"Berto","won":0,"done":false,"total":null,"hidden":1,"cards":["K♦"]}]}"""
        }

        val state = client.tableState(account, "t1")

        assertEquals("id-1", state.turn)
        assertNull(state.players[1].total)
        assertEquals(1, state.players[1].hidden)
    }

    @Test
    fun `server card names become cards`() {
        assertEquals(Card(10, "♠"), parseCard("10♠"))
        assertEquals(Card(1, "♥"), parseCard("A♥"))
        assertEquals(Card(13, "♦"), parseCard("K♦"))
    }
}
