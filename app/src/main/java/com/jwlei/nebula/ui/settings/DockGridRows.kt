package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockExpandable
import com.jwlei.nebula.data.DockParked
import com.jwlei.nebula.data.DockRows
import com.jwlei.nebula.data.GridLimits
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.ui.DockBehind
import com.jwlei.nebula.ui.FolderBehindParts
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: how many icons the dock holds, first in its page's Layout. Fewer
// places than the dock has items hides the rest, still stored (DockRows), so
// the bars that can do it say how many wait.
// Dock rows is the rows that always show, up to five. Expandable dock, under
// it, is the switch of the dock that folds (DockRows), with its own rows
// under it: the rows of the whole dock, which a swipe up on the dock shows,
// whether a launch folds it again, and what is done to the home screen behind
// it (ui/DockBehind).
internal object DockGridRows {

    fun rows(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): List<SettingItem> {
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
                preview = { p, v -> LauncherPreferences.applied(p, DockExpandable.rowsWrites(p, v)) }
            )
        ) + expandable(context, viewModel, leftOut) + behind(context, viewModel, rows) + listOf(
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

    // Gone with the switch off, and with all five rows always showing, where
    // the switch itself says why it does nothing.
    private fun SettingItem.whileExpandable(): SettingItem =
        hiddenWhen { needsOn(R.string.dock_expandable, !DockRows.expandable(it)) }

    // What the switch does, and while it is off how many items keep their
    // places in the rows that went with it (DockParked).
    private fun expandableSummary(context: Context, viewModel: LauncherViewModel, prefs: LauncherPrefs): String {
        val summary = context.getString(R.string.dock_expandable_summary)
        val hidden = if (prefs.dock.dockExpandable) 0 else DockParked.count(viewModel.state.value.model)
        if (hidden == 0) return summary
        return summary + "\n" + context.resources.getQuantityString(R.plurals.dock_expandable_hidden, hidden, hidden)
    }

    // Right under Dock rows: the switch, then the whole dock's rows and
    // whether a launch folds it. The bar counts the rows over the ones always
    // showing and names the whole dock's: every size above Dock rows up to
    // DockRows.MAX, so it never says a size the dock can't have.
    private fun expandable(
        context: Context,
        viewModel: LauncherViewModel,
        leftOut: (LauncherPrefs) -> CharSequence?
    ): List<SettingItem> {
        // The whole dock's rows for `more` over the ones always showing.
        fun size(prefs: LauncherPrefs, more: Int) = DockRows.shown(prefs) + more
        return listOf(
            SettingItem.Toggle(
                R.string.dock_expandable,
                get = { it.dock.dockExpandable },
                set = { viewModel.setDockExpandable(it) },
                subtitle = R.string.dock_expandable_summary,
                subtitleText = { expandableSummary(context, viewModel, it) }
            ).blockedWhen { R.string.dock_expandable_all_rows.takeUnless { _ -> DockExpandable.canExpand(it) } },
            SettingItem.Slider(
                R.string.dock_expanded_rows,
                min = 1, max = DockRows.MAX - 1,
                get = { DockRows.rows(it) - DockRows.shown(it) },
                set = { viewModel.setDockExpandedRows(size(viewModel.state.value.prefs, it)) },
                display = { size(viewModel.state.value.prefs, it).toString() },
                preview = { p, v -> p.withDock { copy(dockExpandedRows = size(p, v)) } },
                note = leftOut
            ).apply { maxBy = { DockRows.MAX - DockRows.shown(it) } }
                // By the stored size: the bar counts from Dock rows, which has a reset of its own.
                .resettable(
                    RowReset(
                        { a, b -> a.dock.dockExpandedRows != b.dock.dockExpandedRows }, DockExpandable::expandedDefault
                    ) {
                        viewModel.setDockExpandedRows(it.dock.dockExpandedRows)
                    }
                ).whileExpandable().nested(),
            // Not the overlay dock's Hide after launching, further down under
            // Display as overlay: this one folds the rows above, that one
            // takes the whole dock away.
            SettingItem.Toggle(
                R.string.dock_close_on_launch,
                get = { it.dock.dockCloseOnLaunch },
                set = { viewModel.set(Pref.dockCloseOnLaunch, it) },
                subtitle = R.string.dock_close_on_launch_summary
            ).whileExpandable().nested()
        )
    }

    // Behind the expanded dock (ui/DockBehind), as Folders' Behind folders is
    // made (FolderBehindRows) and with its choice's names: the choice, and
    // the two bars it goes by, always there under it: one at 0 is what turns
    // its part off, and it must not go from under the finger.
    private fun behind(
        context: Context,
        viewModel: LauncherViewModel,
        rows: SettingsCatalogue.Rows
    ): List<SettingItem> {
        fun store(change: (LauncherPrefs) -> LauncherPrefs) =
            viewModel.setAll(DockBehind.writes(change(viewModel.state.value.prefs)))
        val cantBlur = { R.string.dock_behind_blur_unsupported.takeUnless { DockBehind.canBlur } }
        fun bar(
            title: Int,
            name: Int,
            get: (LauncherPrefs) -> Int,
            set: (LauncherPrefs, Int) -> LauncherPrefs
        ): SettingItem = SettingItem.Slider(
            title,
            min = 0, max = DockBehind.MAX,
            get = get,
            set = { percent -> store { set(it, percent) } },
            display = { offOrPercent(context, it) },
            preview = set
        ).resettable(
            RowReset({ a, b -> get(a) != get(b) }, DockBehind::defaults) { from -> store { set(it, get(from)) } }
        ).searchableBy(R.string.dock_behind_keywords).whileExpandable()
            .nested(2, partOf = R.string.dock_behind)
            .apply {
                fullName = name
                goesOn = true
                movedBy = { now, fresh -> DockBehind.picked(fresh, DockBehind.parts(now)) }
            }
        return listOf(
            rows.choice(
                R.string.dock_behind, FolderBehindParts.entries, DockBehind::parts, { EnumLabels.of(it) },
                subtitle = { prefs ->
                    val now = DockBehind.parts(prefs)
                    listOfNotNull(EnumLabels.of(now), cantBlur().takeIf { now.blurs })
                        .joinToString(context.getString(R.string.separator)) { context.getString(it) }
                }
            ) { parts -> store { DockBehind.picked(it, parts) } }
                // As its bars go back, amounts and all.
                .resettable(
                    RowReset({ a, b -> DockBehind.parts(a) != DockBehind.parts(b) }) { from ->
                        store { DockBehind.setFrom(it, from) }
                    }
                ).searchableBy(R.string.dock_behind_keywords).whileExpandable().nested(),
            bar(R.string.dock_behind_dim, R.string.dock_behind_dim_full, DockBehind::dim) { prefs, percent ->
                prefs.withDock { copy(dockBehindDim = percent) }
            },
            bar(R.string.dock_behind_blur, R.string.dock_behind_blur_full, DockBehind::blur) { prefs, percent ->
                prefs.withDock { copy(dockBehindBlur = percent) }
            }.blockedWhen { cantBlur() }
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
