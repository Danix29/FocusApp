package com.focuslock.app.online

import com.focuslock.app.games.Card
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Account(val id: String, val secret: String, val friendCode: String, val nickname: String)
data class Friend(val id: String, val nickname: String)
data class Duel(
    val id: String, val game: String, val stake: Int, val status: String, val detail: String,
    val winner: String?, val mine: Boolean, val rival: String
)
data class TableSummary(
    val id: String, val stake: Int, val status: String, val host: String, val seated: Boolean, val players: Int
)
data class LedgerEntry(val id: Long, val amount: Int)
data class Snapshot(
    val friends: List<Friend>, val duels: List<Duel>, val tables: List<TableSummary>, val ledger: List<LedgerEntry>
)
data class Seat(
    val id: String, val nickname: String, val cards: List<Card>, val hidden: Int,
    val total: Int?, val done: Boolean, val won: Int
)
data class TableState(
    val status: String, val stake: Int, val host: String, val turn: String?,
    val secondsLeft: Int, val players: List<Seat>
)

/** [code] is the server's reason, or "network" when it could not be reached. */
class OnlineException(val code: String, cause: Throwable? = null) : IOException(code, cause)

fun parseCard(name: String): Card {
    val rank = when (val label = name.dropLast(1)) {
        "A" -> 1
        "J" -> 11
        "Q" -> 12
        "K" -> 13
        else -> label.toInt()
    }
    return Card(rank, name.takeLast(1))
}

/** Calls the database functions. [post] returns the HTTP status and body. Blocking. */
class OnlineClient(private val post: (function: String, body: JSONObject) -> Pair<Int, String>) {

    fun register(nickname: String): Account {
        val json = JSONObject(call("register", JSONObject().put("p_nickname", nickname)))
        return Account(
            json.getString("id"), json.getString("secret"),
            json.getString("friend_code"), json.getString("nickname")
        )
    }

    fun addFriend(account: Account, code: String) {
        call("add_friend", auth(account).put("p_code", code))
    }

    fun createDuel(account: Account, opponent: String, game: String, stake: Int) {
        call("create_duel", auth(account).put("p_opponent", opponent).put("p_game", game).put("p_stake", stake))
    }

    fun answerDuel(account: Account, duel: String, accept: Boolean) {
        call("answer_duel", auth(account).put("p_duel", duel).put("p_accept", accept))
    }

    fun cancelDuel(account: Account, duel: String) {
        call("cancel_duel", auth(account).put("p_duel", duel))
    }

    /** @return the new table's id. */
    fun createTable(account: Account, stake: Int): String =
        call("create_table", auth(account).put("p_stake", stake)).trim().trim('"')

    fun joinTable(account: Account, table: String) = tableCall("join_table", account, table)
    fun leaveTable(account: Account, table: String) = tableCall("leave_table", account, table)
    fun startTable(account: Account, table: String) = tableCall("start_table", account, table)

    fun tableAction(account: Account, table: String, action: String) {
        call("table_action", auth(account).put("p_table", table).put("p_action", action))
    }

    fun tableState(account: Account, table: String): TableState = parsing {
        val json = JSONObject(call("table_state", auth(account).put("p_table", table)))
        TableState(
            json.getString("status"), json.getInt("stake"), json.getString("host"),
            json.optionalString("turn"), json.optInt("seconds_left"),
            json.getJSONArray("players").objects().map {
                val cards = it.getJSONArray("cards")
                Seat(
                    it.getString("id"), it.getString("nickname"),
                    List(cards.length()) { index -> parseCard(cards.getString(index)) },
                    it.getInt("hidden"),
                    if (it.isNull("total")) null else it.getInt("total"),
                    it.getBoolean("done"), it.getInt("won")
                )
            }
        )
    }

    fun sync(account: Account, after: Long): Snapshot = parsing {
        val json = JSONObject(call("sync", auth(account).put("p_after", after)))
        Snapshot(
            json.getJSONArray("friends").objects().map { Friend(it.getString("id"), it.getString("nickname")) },
            json.getJSONArray("duels").objects().map {
                Duel(
                    it.getString("id"), it.getString("game"), it.getInt("stake"), it.getString("status"),
                    it.getString("detail"), it.optionalString("winner"), it.getBoolean("mine"), it.getString("rival")
                )
            },
            json.getJSONArray("tables").objects().map {
                TableSummary(
                    it.getString("id"), it.getInt("stake"), it.getString("status"),
                    it.getString("host"), it.getBoolean("seated"), it.getInt("players")
                )
            },
            json.getJSONArray("ledger").objects().map { LedgerEntry(it.getLong("id"), it.getInt("amount")) }
        )
    }

    private fun tableCall(function: String, account: Account, table: String) {
        call(function, auth(account).put("p_table", table))
    }

    private fun auth(account: Account) = JSONObject().put("p_id", account.id).put("p_secret", account.secret)

    private fun call(function: String, body: JSONObject): String {
        val (status, response) = try {
            post(function, body)
        } catch (e: IOException) {
            throw OnlineException("network", e)
        }
        if (status in 200..299) return response
        val message = try {
            JSONObject(response).optString("message")
        } catch (e: JSONException) {
            ""
        }
        throw OnlineException(message.ifEmpty { "http_$status" })
    }

    private fun <T> parsing(block: () -> T): T = try {
        block()
    } catch (e: JSONException) {
        throw OnlineException("bad_response", e)
    }

    private fun JSONArray.objects() = List(length()) { getJSONObject(it) }

    private fun JSONObject.optionalString(key: String): String? = if (isNull(key)) null else getString(key)

    companion object {
        private const val TIMEOUT_MS = 10_000

        fun over(baseUrl: String, key: String) = OnlineClient { function, body ->
            val connection = URL("$baseUrl/rest/v1/rpc/$function").openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                connection.doOutput = true
                connection.setRequestProperty("apikey", key)
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toString().toByteArray()) }
                val status = connection.responseCode
                val stream = if (status < 400) connection.inputStream else connection.errorStream
                status to (stream?.bufferedReader()?.use { it.readText() } ?: "")
            } finally {
                connection.disconnect()
            }
        }
    }
}
