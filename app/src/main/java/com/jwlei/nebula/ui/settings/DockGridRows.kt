package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockRows
import com.jwlei.nebula.data.GridLimits
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: how many icons the dock holds, first in its page's Layout. Fewer
// places than the dock has items hides the rest, still stored (DockRows), so
// the bars that can do it say how many wait.
internal object DockGridRows {

    fun rows(context: Context, viewModel: LauncherViewModel): List<SettingItem> {
        val leftOut: (LauncherPrefs) -> CharSequence? = { prefs ->
            DockRows.leftOut(viewModel.state.value.model, prefs).takeIf { it > 0 }
                ?.let { context.resources.getQuantityString(R.plurals.dock_items_left_out, it, it) }
        }
        return listOf(
            SettingItem.Slider(
                R.string.dock_columns,
                min = 3, max = GridLimits.DOCK,
                bigGridMax = GridLimits.DOCK_BIG,
                get = { it.dock.dockCount },
                set = { viewModel.set(Pref.dockCount, it) },
                display = { it.toString() },
                preview = { p, v -> p.withDock { copy(dockCount = v) } },
                note = leftOut
            ),
            SettingItem.Slider(
                R.string.dock_rows,
                min = 1, max = DockRows.MAX,
                get = { DockRows.rows(it) },
                set = { viewModel.setDockRows(it) },
                display = { it.toString() },
                preview = { p, v -> p.withDock { copy(dockRows = v) } }
            ),
            SettingItem.Slider(
                R.string.dock_pages,
                min = 1, max = Pref.DOCK_PAGES_MAX,
                get = { it.dock.dockPages },
                set = { viewModel.set(Pref.dockPages, it) },
                display = { it.toString() },
                note = {
                    leftOut(it) ?: context.getString(R.string.dock_pages_note).takeIf { _ -> it.dock.dockPages > 1 }
                }
            )
        ) + ofPages(viewModel)
    }

    // Right under Dock pages, going on from it, and gone together with one
    // page. Not nested: only a switch or a row folds the rows under it
    // (SettingsAdapter).
    private fun ofPages(viewModel: LauncherViewModel): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.dock_infinite,
            get = { it.dock.dockInfiniteScroll },
            set = { viewModel.set(Pref.dockInfiniteScroll, it) }
        ),
        SettingItem.Toggle(
            R.string.dock_remember_page,
            get = { it.dock.dockRememberPosition },
            set = { viewModel.set(Pref.dockRememberPosition, it) },
            subtitle = R.string.dock_remember_page_summary
        )
    ).map { row -> row.hiddenWhen { dependsOn(R.string.dock_pages, it.dock.dockPages <= 1) }.apply { goesOn = true } }
}
