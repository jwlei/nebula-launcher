package com.jwlei.nebula.ui

import android.content.pm.ShortcutInfo
import com.jwlei.nebula.data.AddedShortcut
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
        return listed(menu.arranged(sorted(shortcuts, manifest, rank, id), id))
    }

    // Nebula: an app's menu: its own and those added to it (#74). added: those
    // of the menu's that may show now.
    fun of(shortcuts: List<ShortcutInfo>, menu: ShortcutMenu, added: List<AddedShortcut>): Listed<MenuShortcut> =
        listed(menu.arranged(added.map(MenuShortcut::Added) + sorted(shortcuts).map(MenuShortcut::Own)) { it.id })

    private fun <T> listed(all: List<T>) = Listed(all.take(MAX_SHORTCUTS), all.drop(MAX_SHORTCUTS))

    // Nebula: the whole list in that order, for the add sheet.
    fun sorted(shortcuts: List<ShortcutInfo>): List<ShortcutInfo> =
        sorted(shortcuts, { it.isDeclaredInManifest }, { it.rank }, { it.id })

    private fun <T> sorted(
        shortcuts: List<T>, manifest: (T) -> Boolean, rank: (T) -> Int, id: (T) -> String
    ): List<T> = shortcuts.sortedWith(compareByDescending(manifest).thenBy(rank).thenBy(id))
}
