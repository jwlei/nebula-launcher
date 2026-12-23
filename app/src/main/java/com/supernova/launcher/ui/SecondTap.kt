package com.supernova.launcher.ui

import com.supernova.launcher.ui.theme.Contrast

// Nebula: a removal that takes two taps, on a page in Desktop previews
// (addConfirmRow) and in edit mode (EditRemoveButton). The
// first only asks, the second does it. One that comes at once is the tail of
// a double tap, which has read nothing: it is let pass, and the question stands.
internal class SecondTap {

    enum class Answer { ASK, TOO_SOON, DO }

    private var askedAt: Long? = null
    val asking: Boolean get() = askedAt != null

    // nowMs: any clock that only runs forward.
    fun tap(nowMs: Long): Answer {
        val asked = askedAt
        return when {
            asked == null -> Answer.ASK.also { askedAt = nowMs }
            nowMs - asked < DOUBLE_TAP_MS -> Answer.TOO_SOON
            else -> Answer.DO.also { askedAt = null }
        }
    }

    fun forget() {
        askedAt = null
    }

    companion object {
        // Android's own (ViewConfiguration.getDoubleTapTimeout).
        const val DOUBLE_TAP_MS = 300L

        // Behind a white icon, on edit mode's dark stage.
        const val FILL = 0xFFD93025.toInt()

        // On a surface whose text is this color: a light red where that is
        // light, a deep one where it is dark.
        fun inkBeside(text: Int): Int =
            if (Contrast.tone(text) > HALF_TONE) LIGHT_RED else DEEP_RED

        private const val LIGHT_RED = 0xFFF2B8B5.toInt()
        private const val DEEP_RED = 0xFFB3261E.toInt()
        private const val HALF_TONE = 50.0
    }
}
