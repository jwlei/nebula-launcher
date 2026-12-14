package com.supernova.launcher.ui

// Nebula: the popup rows that became a choice after lists of them were
// already saved. Such a list doesn't name them, so it reads as the menu was
// then: shortcuts shown, and Make private where Hide from drawer was. Only
// an answer that differs from that is saved, as "NO_" and the row's name.
object LaterPopupRows {
    private const val OFF = "NO_"
    private val rows = listOf(PopupExtraRow.SHORTCUTS, PopupExtraRow.LOCK)

    fun read(tokens: List<String>, named: Set<PopupExtraRow>): Set<PopupExtraRow> =
        named + rows.filter { shownBefore(it, named) && OFF + it.name !in tokens }

    fun offTokens(shown: Set<PopupExtraRow>): List<String> =
        rows.filter { it !in shown && shownBefore(it, shown) }.map { OFF + it.name }

    private fun shownBefore(row: PopupExtraRow, named: Set<PopupExtraRow>): Boolean =
        row == PopupExtraRow.SHORTCUTS || PopupExtraRow.HIDE in named
}
