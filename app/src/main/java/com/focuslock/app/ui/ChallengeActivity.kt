package com.focuslock.app.ui

import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AppCompatActivity
import com.focuslock.app.databinding.ActivityChallengeBinding
import com.focuslock.app.games.MathChallenge
import com.focuslock.app.restrict.RestrictionManager

class ChallengeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChallengeBinding
    private val challenge = MathChallenge()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChallengeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnAnswer.setOnClickListener { submit() }
        binding.etAnswer.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) submit()
            action == EditorInfo.IME_ACTION_DONE
        }
        binding.btnExit.setOnClickListener { finish() }
        render()
    }

    private fun submit() {
        val value = binding.etAnswer.text.toString().toIntOrNull() ?: return
        binding.tvFeedback.text = when (val result = challenge.answer(value)) {
            MathChallenge.Result.Correct -> "Correcto"
            MathChallenge.Result.Wrong -> "Fallo: la racha empieza de nuevo"
            is MathChallenge.Result.Completed -> "Has ganado ${result.minutes} min"
        }
        binding.etAnswer.text.clear()
        render()
    }

    private fun render() {
        val remaining = RestrictionManager.earnRemainingMinutes()
        val (a, b, c) = challenge.question
        binding.tvQuestion.text = "$a × $b + $c"
        binding.tvStatus.text = if (remaining > 0) {
            "Racha ${challenge.solved}/${MathChallenge.TARGET} · quedan $remaining min por ganar hoy"
        } else {
            "Ya has ganado el máximo de hoy"
        }
        binding.btnAnswer.isEnabled = remaining > 0
        binding.etAnswer.isEnabled = remaining > 0
    }
}
