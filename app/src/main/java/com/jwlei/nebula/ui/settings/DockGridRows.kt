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
// The dock can fold (DockRows): Dock rows is the rows always showing, and
// Rows when expanded the whole dock's, which a swipe up on the dock shows.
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
                get = { DockRows.shown(it) },
                set = { viewModel.setDockRows(it) },
                display = { it.toString() },
                preview = { p, v -> p.withDock { copy(dockRows = v) } }
            )
        ) + whenExpanded(context, viewModel, leftOut) + listOf(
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

    // Right under Dock rows. The bar counts the rows over the ones always
    // showing and names the whole dock's: Off, then every size above Dock rows
    // up to DockRows.MAX, so it never says a size the dock can't have. The
    // stored size is left alone by Dock rows: raised to it or past it the bar
    // says Off, and lowered again the dock expands to what it did. With
    // DockRows.MAX rows always showing there is nothing to expand to.
    private fun whenExpanded(
        context: Context,
        viewModel: LauncherViewModel,
        leftOut: (LauncherPrefs) -> CharSequence?
    ): List<SettingItem> {
        val off = context.getString(R.string.mode_off)
        val how = context.getString(R.string.dock_expanded_rows_note)
        // The whole dock's rows for `more` over the ones always showing.
        fun size(prefs: LauncherPrefs, more: Int) = if (more > 0) DockRows.shown(prefs) + more else 0
        return listOf(
            SettingItem.Slider(
                R.string.dock_expanded_rows,
                min = 0, max = DockRows.MAX - 1,
                get = { DockRows.rows(it) - DockRows.shown(it) },
                set = { viewModel.setDockExpandedRows(size(viewModel.state.value.prefs, it)) },
                display = { if (it > 0) size(viewModel.state.value.prefs, it).toString() else off },
                preview = { p, v -> p.withDock { copy(dockExpandedRows = size(p, v)) } },
                note = { leftOut(it) ?: how.takeIf { _ -> DockRows.expandable(it) } }
            ).apply {
                maxBy = { DockRows.MAX - DockRows.shown(it) }
                noteAt = { prefs, more -> leftOut(prefs) ?: how.takeIf { more > 0 } }
            }.hiddenWhen { dependsOn(R.string.dock_rows, DockRows.shown(it) >= DockRows.MAX) },
            // Not the overlay dock's Hide after launching, further down under
            // Display as overlay: this one folds the rows above, that one
            // takes the whole dock away.
            SettingItem.Toggle(
                R.string.dock_close_on_launch,
                get = { it.dock.dockCloseOnLaunch },
                set = { viewModel.set(Pref.dockCloseOnLaunch, it) },
                subtitle = R.string.dock_close_on_launch_summary
            ).hiddenWhen { dependsOn(R.string.dock_expanded_rows, !DockRows.expandable(it)) }.apply { goesOn = true }
        )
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
