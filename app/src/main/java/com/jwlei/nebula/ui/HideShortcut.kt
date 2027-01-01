package com.jwlei.nebula.ui

import android.view.View
import com.jwlei.nebula.R
import com.jwlei.nebula.data.HiddenShortcut

// Nebula (#69): Hide shortcut, from a shortcut's own menu: out of its app's menu
// and of search, as the eye on Manage shortcuts does, and the way back.
internal object HideShortcut {

    fun run(host: View, viewModel: LauncherViewModel, shortcut: DragPayload.DrawerShortcut) {
        val (app, serial) = shortcut.packageName to shortcut.userSerial
        viewModel.editShortcutMenu(serial, app) { hiding(HiddenShortcut(shortcut.shortcutId, shortcut.label)) }
        val said = host.context.getString(R.string.shortcut_hidden_done, shortcut.label)
        UndoBar.make(host, said, elevationPx = host.dp(UndoBar.OVER_OVERLAYS_DP)) {
            viewModel.editShortcutMenu(serial, app) { showing(shortcut.shortcutId) }
        }.show()
    }
}
