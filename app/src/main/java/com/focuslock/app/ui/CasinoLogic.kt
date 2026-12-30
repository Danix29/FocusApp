package com.focuslock.app.ui

/** Animation needed to bring one card position up to date. */
sealed interface CardChange {
    data class Deal(val index: Int) : CardChange
    data class Flip(val index: Int) : CardChange
}

/** Cards are identified by their text; null is a face-down card. */
fun cardChanges(shown: List<String?>, target: List<String?>): List<CardChange> =
    target.indices.mapNotNull { index ->
        when {
            index >= shown.size -> CardChange.Deal(index)
            shown[index] != target[index] -> CardChange.Flip(index)
            else -> null
        }
    }

/** Music must never override silent mode or what the user is already listening to. */
fun mayPlayMusic(muted: Boolean, ringerNormal: Boolean, otherAudioPlaying: Boolean): Boolean =
    !muted && ringerNormal && !otherAudioPlaying
