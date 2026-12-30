package com.jwlei.nebula.ui

// Nebula: the popup rows that became a choice after lists of them were
// already saved. Such a list doesn't name them, so it reads as the menu was
// then: shortcuts shown, Pin to favorites in the drawer's menu (the one
// whose defaults have it), Lock drawer in the drawer's own menus,
// notifications (unless their one switch was off, PopupMenus), App info,
// Remove and Resize, which every menu had, and Make private where Hide from
// drawer was. Only
// an answer that differs from that is saved, as "NO_" and the row's name.
object LaterPopupRows {
    private const val OFF = "NO_"
    private val rows = listOf(
        PopupExtraRow.SHORTCUTS, PopupExtraRow.LOCK, PopupExtraRow.FAVORITES_ROW,
        PopupExtraRow.NOTIFICATIONS, PopupExtraRow.DRAWER_LOCK, PopupExtraRow.APP_INFO,
        PopupExtraRow.REMOVE, PopupExtraRow.RESIZE
    )

    fun read(tokens: List<String>, named: Set<PopupExtraRow>, defaults: Set<PopupExtraRow>): Set<PopupExtraRow> =
        named + rows.filter { it in defaults && shownBefore(it, named) && OFF + it.name !in tokens }

    fun offTokens(shown: Set<PopupExtraRow>): List<String> =
        rows.filter { it !in shown && shownBefore(it, shown) }.map { OFF + it.name }

    private fun shownBefore(row: PopupExtraRow, named: Set<PopupExtraRow>): Boolean =
        row != PopupExtraRow.LOCK || PopupExtraRow.HIDE in named
}
