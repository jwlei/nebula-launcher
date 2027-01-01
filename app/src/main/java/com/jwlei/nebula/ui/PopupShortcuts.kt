package com.jwlei.nebula.ui

import android.content.pm.ShortcutInfo
import com.jwlei.nebula.data.ShortcutMenu

internal object PopupShortcuts {
    const val MAX_SHORTCUTS = 4

    // Nebula: the ones listed right away, and the rest, which the menu has
    // folded under a row of their own (NebulaPopupMenu.foldShortcuts).
    class Listed<T>(val first: List<T>, val more: List<T>)

    // Manifest and dynamic shortcuts have separate ranks. List manifest
    // actions first, then dynamic entries, using the app's order within
    // each group. Break ties by id so query order can't change the cut.
    fun <T> select(
        shortcuts: List<T>,
        manifest: (T) -> Boolean,
        rank: (T) -> Int,
        id: (T) -> String,
        // Nebula: the user's own choice and order of them (Manage shortcuts).
        menu: ShortcutMenu = ShortcutMenu()
    ): Listed<T> {
        val sorted = menu.arranged(sorted(shortcuts, manifest, rank, id), id)
        return Listed(sorted.take(MAX_SHORTCUTS), sorted.drop(MAX_SHORTCUTS))
    }

    // Nebula: the whole list in that order, for the add sheet.
    fun sorted(shortcuts: List<ShortcutInfo>): List<ShortcutInfo> =
        sorted(shortcuts, { it.isDeclaredInManifest }, { it.rank }, { it.id })

    private fun <T> sorted(
        shortcuts: List<T>, manifest: (T) -> Boolean, rank: (T) -> Int, id: (T) -> String
    ): List<T> = shortcuts.sortedWith(compareByDescending(manifest).thenBy(rank).thenBy(id))
}
