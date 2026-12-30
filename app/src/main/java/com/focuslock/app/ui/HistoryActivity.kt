package com.focuslock.app.ui

import com.focuslock.app.R
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.focuslock.app.FocusLockApp
import com.focuslock.app.databinding.ActivityHistoryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val historyDb = (application as FocusLockApp).historyDb
        val (wins, losses) = historyDb.winLossCount()
        binding.tvStats.text = "Con premio: $wins    Sin premio: $losses"

        val format = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
        val sessions = historyDb.recentGameSessions()

        if (sessions.isEmpty()) {
            val empty = TextView(this)
            empty.text = "Todavía no hay partidas registradas."
            empty.setTextColor(themeColor(R.attr.flTextSoft))
            binding.containerHistory.addView(empty)
        }

        for (session in sessions) {
            val line = TextView(this)
            val date = format.format(Date(session.timestamp))
            line.text = "${historyLine(session.gameType, session.won, session.betMin)}\n" +
                "$date, saldo ${session.balanceAfterMin} min"
            line.textSize = 16f
            line.setTextColor(themeColor(R.attr.flText))
            line.setPadding(0, dp(10), 0, dp(10))
            binding.containerHistory.addView(line)
        }
    }
}
