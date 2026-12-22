package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.LetterGroups

// Nebula: the steps of the Rows to put first bar: 1 to LetterGroups.MOST
// rows, then every one of them, which is stored as LetterGroups.ALL.
internal object LetterFirstSteps {

    val range: IntRange = 1..LetterGroups.MOST + 1

    fun toStep(first: Int): Int =
        if (first == LetterGroups.ALL) range.last else first.coerceIn(range.first, LetterGroups.MOST)

    fun toFirst(step: Int): Int =
        if (step >= range.last) LetterGroups.ALL else step.coerceAtLeast(range.first)
}
