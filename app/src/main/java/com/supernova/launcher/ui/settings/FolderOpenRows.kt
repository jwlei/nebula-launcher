package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderDirection
import com.supernova.launcher.data.FolderGrow
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.FolderOpen
import com.supernova.launcher.data.GridLimits
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.FolderMode
import com.supernova.launcher.ui.FolderScroll
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: how a folder opens. On the Folders page (F3): as a card, full
// screen or static (with the edge it grows from), a card's side of its
// icon, and the rows it shows before scrolling. On one folder's page (F2)
// the same, each its own or the Folders page's, with its columns and
// scrolling.
internal object FolderOpenRows {

    private val OPENS = listOf(FolderOpen.WINDOW, FolderOpen.FULL_SCREEN, FolderOpen.IMMERSIVE, FolderOpen.STATIC)

    // The ways the Folders page keeps in its own look; the others are said
    // by the folder mode alone.
    private val PAGE_LOOK_OPENS = setOf(FolderOpen.STATIC, FolderOpen.IMMERSIVE)
    // Nebula: where a card opens, two choices (decision of 18 December): on
    // the folder's own row, over its icon, or one row away from the finger.
    // A look stored with UP or DOWN still opens that way and is named so,
    // but neither is offered. A folder's own says AWAY, as its null follows
    // the Folders page; the page's one row away is null, the default.
    internal val SIDES = listOf(FolderDirection.ON_ICON, FolderDirection.AWAY)
    internal val PAGE_SIDES = listOf(FolderDirection.ON_ICON, null)

    // The most rows a folder can be set to show.
    private const val MAX_ROWS = 8

    fun own(context: Context, rows: FolderStyleRows): List<SettingItem> {
        val open = FolderStyleRows.Own<FolderOpen>(
            { look -> look.open?.let { if (it == FolderOpen.SAME_ROW) FolderOpen.WINDOW else it } },
            { look, v -> look.copy(open = v) }
        )
        val name: (Int) -> String = context::getString
        // How it opens with the page's way in its place.
        val opens: (LauncherPrefs) -> FolderOpen = { pageOpen(rows.look().over(FolderLooks.page(it)), it) }
        return listOf(
            SettingItem.Header(R.string.group_folder_window),
            rows.choice(R.string.folder_look_open, OPENS, { name(openLabel(it)) }, open) {
                name(openLabel(pageOpen(FolderLooks.page(it), it)))
            },
            rows.choice(
                R.string.folder_look_grow, FolderGrow.entries, { name(growLabel(it)) },
                FolderStyleRows.Own({ it.grow }) { look, v -> look.copy(grow = v) }
                // Following: the page's edge, else this way of opening's own.
            ) { name(growLabel(FolderLook(open = opens(it), grow = FolderLooks.page(it).grow).growEdge)) }
                .hiddenWhen { dependsOn(R.string.folder_look_open, !FolderLook(open = opens(it)).grows) }.nested(),
            rows.choice(
                R.string.folder_card_side, SIDES, { name(sideLabel(it)) },
                FolderStyleRows.Own({ it.direction }) { look, v -> look.copy(direction = v) }
            ) { name(sideLabel(FolderLooks.page(it).direction)) }
                .hiddenWhen { dependsOn(R.string.folder_look_open, opens(it) != FolderOpen.WINDOW) }.nested(),
            rows.choice(
                R.string.folder_columns_named, (1..GridLimits.FOLDER_COLUMNS_BIG).toList(), { it.toString() },
                FolderStyleRows.Own({ it.columns }) { look, v -> look.copy(columns = v) }
            ) { if (it.folderColumns == 0) name(R.string.folder_columns_auto) else it.folderColumns.toString() },
            rows.choice(
                R.string.folder_look_rows, (1..MAX_ROWS).toList(), { it.toString() },
                FolderStyleRows.Own({ it.rows }) { look, v -> look.copy(rows = v) }
            ) { FolderLooks.page(it).rows?.toString() ?: name(R.string.folder_rows_fit) },
            rows.choice(
                R.string.folder_scroll, FolderScroll.entries, { name(EnumLabels.of(it)) },
                FolderStyleRows.Own({ it.scroll }) { look, v -> look.copy(scroll = v) }
            ) { name(EnumLabels.of(it.folderScroll)) }
        )
    }

    // The Folders page's: Opens as, then the rows that go with its way, and
    // the grid it shows: columns (the page's own row) over the rows.
    fun page(
        context: Context,
        viewModel: LauncherViewModel,
        pick: (Choice) -> Unit,
        columns: SettingItem
    ): List<SettingItem> {
        fun edit(change: (FolderLook) -> FolderLook) {
            val extras = DrawerExtras.of(viewModel.state.value.prefs)
            viewModel.set(Pref.drawerExtras, extras.copy(folderPage = change(extras.folderPage)).encode())
        }
        fun extras(change: (DrawerExtras) -> DrawerExtras) {
            val now = DrawerExtras.of(viewModel.state.value.prefs)
            viewModel.set(Pref.drawerExtras, change(now).encode())
        }
        val choose = Chooser(context, pick) { viewModel.state.value.prefs }
        val resets = FolderOpenResets({ viewModel.state.value.prefs }) { viewModel.setAll(it) }
        return listOf(
            choose.row(R.string.folder_mode, OPENS, ::openLabel, { pageOpen(FolderLooks.page(it), it) }) {
                viewModel.setAll(opensWrites(viewModel.state.value.prefs, it))
            }.resettable(resets.opens),
            choose.row(R.string.folder_look_grow, FolderGrow.entries, ::growLabel, { FolderLooks.page(it).growEdge }) {
                edit { look -> look.copy(grow = it) }
            }.resettable(resets.grow)
                .hiddenWhen { dependsOn(R.string.folder_mode, !FolderLooks.page(it).grows) }.nested(),
            choose.row(R.string.folder_card_side, PAGE_SIDES, ::sideLabel, {
                FolderLooks.page(it).direction
            }) { edit { look -> look.copy(direction = it) } }.windowOnly(),
            // Center the window on: its icon's middle, or the screen's
            // (which was a switch, Centered).
            choose.row(R.string.folder_card_across, listOf(false, true), {
                if (it) R.string.folder_centred else R.string.folder_across_icon
            }, {
                DrawerExtras.of(it).folderCentred
            }) { on -> extras { it.copy(folderCentred = on) } }.windowOnly(),
            SettingItem.Toggle(
                R.string.folder_arrow,
                get = { DrawerExtras.of(it).folderArrow },
                set = { on -> extras { it.copy(folderArrow = on) } },
                subtitle = R.string.folder_arrow_summary
            ).windowOnly(),
            SettingItem.Toggle(
                R.string.folder_large_title,
                get = { DrawerExtras.of(it).folderLargeTitle },
                set = { on -> extras { it.copy(folderLargeTitle = on) } },
                subtitle = R.string.folder_large_title_summary
            ).hiddenWhen {
                // It enlarges the name, so there must be one.
                dependsOn(R.string.folder_mode, pageOpen(FolderLooks.page(it), it) != FolderOpen.IMMERSIVE)
                    ?: needsOn(R.string.folder_show_name, !it.folderShowName)
            }.nested(),
            columns,
            choose.row(R.string.folder_look_rows, listOf(null) + (1..MAX_ROWS).toList(), { null }, {
                FolderLooks.page(it).rows
            }) { edit { look -> look.copy(rows = it) } }
        )
    }

    // A row of the Window way of opening only.
    private fun SettingItem.windowOnly(): SettingItem =
        hiddenWhen { dependsOn(R.string.folder_mode, pageOpen(FolderLooks.page(it), it) != FolderOpen.WINDOW) }
            .nested()

    // Card and full screen are the old Window and Immersive; Static is the
    // page's look, the folder mode left as it was. Immersive full screen is
    // the page's look too, with the folder mode full screen, so whatever
    // reads only the mode treats it as full screen. grow: the edge with it,
    // kept as it is but for a reset (FolderOpenResets).
    fun opensWrites(
        prefs: LauncherPrefs,
        open: FolderOpen,
        grow: FolderGrow? = FolderLooks.page(prefs).grow
    ): List<PrefWrite<*>> {
        val extras = DrawerExtras.of(prefs)
        val page = extras.folderPage.copy(open = open.takeIf { it in PAGE_LOOK_OPENS }, grow = grow)
        val writes = mutableListOf<PrefWrite<*>>(PrefWrite(Pref.drawerExtras, extras.copy(folderPage = page).encode()))
        if (open != FolderOpen.STATIC) {
            val fullScreen = open == FolderOpen.FULL_SCREEN || open == FolderOpen.IMMERSIVE
            writes += PrefWrite(Pref.folderMode, if (fullScreen) FolderMode.IMMERSIVE else FolderMode.WINDOW)
        }
        return writes
    }

    // How the page opens a folder: its look's Static or Immersive, else by
    // its folder mode.
    fun pageOpen(look: FolderLook, prefs: LauncherPrefs): FolderOpen = when (look.open) {
        FolderOpen.STATIC -> FolderOpen.STATIC
        FolderOpen.IMMERSIVE -> FolderOpen.IMMERSIVE
        FolderOpen.FULL_SCREEN -> FolderOpen.FULL_SCREEN
        FolderOpen.WINDOW, FolderOpen.SAME_ROW -> FolderOpen.WINDOW
        null -> if (prefs.folderMode == FolderMode.IMMERSIVE) FolderOpen.FULL_SCREEN else FolderOpen.WINDOW
    }

    // Nebula (F3): how many folders have settings of their own, and a way to
    // put every one back to following the Folders page, with Undo. It is
    // about those folders, not the page's groups, so it has a card alone.
    fun ownStyles(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions): SettingItem =
        SettingItem.Row(
            R.string.folder_own_styles_reset,
            subtitle = {
                val count = viewModel.ownFolderLooks().count
                context.resources.getQuantityString(R.plurals.folder_own_styles, count, count)
            },
            onClick = {
                val before = viewModel.ownFolderLooks()
                viewModel.setOwnFolderLooks(FolderLooks.Owned(emptyMap(), emptyMap()))
                actions.undoBar(context.getString(R.string.folder_own_styles_reset_done)) {
                    viewModel.setOwnFolderLooks(before)
                }
            },
            visibleIf = { viewModel.ownFolderLooks().count > 0 },
            // Nebula: it runs on the tap, so no chevron (RowLook.end).
            look = SettingItem.RowLook(end = 0)
        ).searchableBy(R.string.folder_own_styles_keywords).leadingCard()

    fun openLabel(open: FolderOpen): Int = when (open) {
        FolderOpen.WINDOW, FolderOpen.SAME_ROW -> R.string.folder_open_window
        FolderOpen.FULL_SCREEN -> R.string.folder_open_full_screen
        FolderOpen.IMMERSIVE -> R.string.folder_open_immersive
        FolderOpen.STATIC -> R.string.folder_open_static
    }

    private fun growLabel(grow: FolderGrow): Int = when (grow) {
        FolderGrow.TOP -> R.string.folder_grow_top
        FolderGrow.CENTER -> R.string.folder_grow_center
        FolderGrow.BOTTOM -> R.string.folder_grow_bottom
    }

    private fun sideLabel(side: FolderDirection?): Int = when (side) {
        null, FolderDirection.AWAY -> R.string.folder_opens_row_away
        FolderDirection.UP -> R.string.folder_direction_up
        FolderDirection.DOWN -> R.string.folder_direction_down
        FolderDirection.ON_ICON -> R.string.folder_opens_on_row
    }

    // A Folders page row: one of values, its label from a string, or the
    // number itself (null as many rows as fit).
    private class Chooser(
        private val context: Context,
        private val pick: (Choice) -> Unit,
        private val prefs: () -> LauncherPrefs
    ) {
        fun <T> row(
            title: Int,
            values: List<T>,
            label: (T) -> Int?,
            current: (LauncherPrefs) -> T,
            set: (T) -> Unit
        ): SettingItem {
            val name: (T) -> String = { value ->
                label(value)?.let(context::getString) ?: value?.toString()
                    ?: context.getString(R.string.folder_rows_fit)
            }
            return SettingItem.Row(title, subtitle = { name(current(it)) }, onClick = {
                val now = current(prefs())
                pick(Choice(title, values.map(name), values.indexOf(now), onPick = { set(values[it]) }))
            }).resettable(RowReset.of(current, set))
        }
    }
}
