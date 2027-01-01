package com.jwlei.nebula.ui

import android.content.Context
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerShortcuts
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.databinding.SheetAppEditBinding

// Nebula (#69): under the name in an app's Edit, how many of its shortcuts its
// menu lists and how many are hidden, and the page that changes it
// (ShortcutsPage). An app without any has the row too, to add one (#74).
internal object ManageShortcutsRow {

    fun bind(context: Context, viewModel: LauncherViewModel, app: LaunchableApp, binding: SheetAppEditBinding) {
        val rows = ShortcutRows.of(viewModel, viewModel.state.value.prefs, app)
            .takeUnless { DrawerShortcuts.isOne(app) }
        binding.shortcutsRow.isVisible = rows != null
        if (rows == null) return
        fun count(now: ShortcutRows) {
            binding.shortcutsCount.text = if (now.shown.isEmpty() && now.hidden.isEmpty()) {
                context.getString(R.string.shortcut_add)
            } else {
                context.getString(R.string.manage_shortcuts_count, now.shown.size, now.hidden.size)
            }
        }
        count(rows)
        binding.shortcutsRow.setOnClickListener { ShortcutsPage(context, viewModel, app, ::count).show() }
    }
}
