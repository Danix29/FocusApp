package com.focuslock.app.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.focuslock.app.databinding.ActivityMemoryBinding
import com.focuslock.app.games.MemoryGame
import com.focuslock.app.restrict.RestrictionManager

class MemoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMemoryBinding
    private lateinit var game: MemoryGame
    private val tiles by lazy { (0 until binding.board.childCount).map { binding.board.getChildAt(it) as Button } }
    /** A mismatched pair stays visible until this runs. */
    private var hide: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMemoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tiles.forEachIndexed { index, tile -> tile.setOnClickListener { flip(index) } }
        binding.btnAgain.setOnClickListener { start() }
        binding.btnExit.setOnClickListener { finish() }
        start()
    }

    override fun onDestroy() {
        hide?.let(binding.root::removeCallbacks)
        super.onDestroy()
    }

    private fun start() {
        game = MemoryGame()
        tiles.indices.forEach { cover(it) }
        binding.tvResult.text = ""
        binding.btnAgain.visibility = View.GONE
        status()
    }

    private fun flip(index: Int) {
        if (hide != null) return
        val previous = tiles.indices.firstOrNull { tiles[it].tag == true && it !in game.matched }
        val result = game.flip(index)
        if (result == MemoryGame.Flip.Ignored) return
        uncover(index)
        when (result) {
            MemoryGame.Flip.Miss -> {
                hide = Runnable {
                    cover(index)
                    previous?.let(::cover)
                    hide = null
                }
                binding.root.postDelayed(hide, PEEK_MS)
            }
            is MemoryGame.Flip.Completed -> {
                binding.tvResult.text =
                    if (result.minutes > 0) "Completado: ganas ${result.minutes} min"
                    else if (game.moves > MemoryGame.MAX_MOVES) "Completado, pero en demasiados turnos"
                    else "Completado. Hoy ya no puedes ganar más."
                binding.btnAgain.visibility = View.VISIBLE
            }
            else -> Unit
        }
        status()
    }

    private fun uncover(index: Int) {
        tiles[index].tag = true
        tiles[index].text = game.faces[index]
        tiles[index].contentDescription = "Ficha ${index + 1}: ${game.faces[index]}"
    }

    private fun cover(index: Int) {
        tiles[index].tag = false
        tiles[index].text = "?"
        tiles[index].contentDescription = "Ficha ${index + 1} tapada"
    }

    private fun status() {
        binding.tvStatus.text = "Turnos ${game.moves}/${MemoryGame.MAX_MOVES} · quedan " +
            "${RestrictionManager.earnRemainingMinutes()} min por ganar hoy"
    }

    private companion object {
        const val PEEK_MS = 900L
    }
}
