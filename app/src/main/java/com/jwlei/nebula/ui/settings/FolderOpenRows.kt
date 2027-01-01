package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.FolderDirection
import com.jwlei.nebula.data.FolderGrow
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.FolderOpen
import com.jwlei.nebula.data.FolderPlaces
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PartWrite
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.ui.FolderLooks
import com.jwlei.nebula.ui.FolderMode
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.ListWords
import com.jwlei.nebula.ui.editDrawerExtras

// Nebula: how a folder opens, on the Folders page (F3) and on one folder's
// page (F2), where each is its own or the Folders page's.
internal object FolderOpenRows {

    private val OPENS = listOf(FolderOpen.WINDOW, FolderOpen.FULL_SCREEN, FolderOpen.IMMERSIVE, FolderOpen.STATIC)

    // The ways the Folders page keeps in its own look; the others are said
    // by the folder mode alone.
    private val PAGE_LOOK_OPENS = setOf(FolderOpen.STATIC, FolderOpen.IMMERSIVE)
    // Where a card opens, two choices (decision of 18 December): on the
    // folder's own row, over its icon, or one row away from the finger. A look
    // stored with UP or DOWN still opens that way and is named so, but neither
    // is offered. A folder's own says AWAY, as its null follows the Folders
    // page; the page's AWAY is null, the default.
    internal val SIDES = listOf(FolderDirection.ON_ICON, FolderDirection.AWAY)
    internal val PAGE_SIDES = listOf(FolderDirection.ON_ICON, null)

    fun own(context: Context, rows: FolderStyleRows): List<SettingItem> {
        val open = FolderStyleRows.Own<FolderOpen>(
            { look -> look.open?.let { if (it == FolderOpen.SAME_ROW) FolderOpen.WINDOW else it } },
            { look, v -> look.copy(open = v) }
        )
        val name: (Int) -> String = context::getString
        // How it opens with the page's way in its place.
        val opens: (LauncherPrefs) -> FolderOpen = { pageOpen(rows.look().over(FolderLooks.page(it)), it) }
        return listOf(
            SettingItem.Header(R.string.group_open_folder),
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
            rows.toggle(
                R.string.folder_close_on_launch,
                FolderStyleRows.Own({ it.closeOnLaunch }) { look, v -> look.copy(closeOnLaunch = v) },
                about = R.string.folder_close_on_launch_summary
            ) { it.folders.folderCloseOnLaunch }
        )
    }

    // The Folders page's: Opens as, then the rows that go with its way, and
    // its animation (the page's own row).
    fun page(
        viewModel: LauncherViewModel,
        rows: SettingsCatalogue.Rows,
        animation: SettingItem
    ): List<SettingItem> {
        fun edit(change: (FolderLook) -> FolderLook) =
            viewModel.editDrawerExtras { copy(folderPage = change(folderPage)) }
        val resets = FolderOpenResets({ viewModel.state.value.prefs }) { viewModel.setAll(it) }
        return listOf(
            rows.choice(R.string.folder_mode, OPENS, { pageOpen(FolderLooks.page(it), it) }, ::openLabel) {
                viewModel.setAll(opensWrites(viewModel.state.value.prefs, it))
            }.resettable(resets.opens),
            rows.choice(R.string.folder_look_grow, FolderGrow.entries, { FolderLooks.page(it).growEdge }, ::growLabel) {
                edit { look -> look.copy(grow = it) }
            }.resettable(resets.grow)
                .hiddenWhen { dependsOn(R.string.folder_mode, !FolderLooks.page(it).grows) }.nested(),
            rows.choice(R.string.folder_card_side, PAGE_SIDES, { FolderLooks.page(it).direction }, ::sideLabel) {
                edit { look -> look.copy(direction = it) }
            }.windowOnly(),
            // Center the window on: its icon's middle, or the screen's
            // (once a switch, Centered: folderCentred).
            rows.choice(
                R.string.folder_card_across, listOf(false, true), { DrawerExtras.of(it).folderCentred },
                { if (it) R.string.folder_centred else R.string.folder_across_icon }
            ) { on -> viewModel.editDrawerExtras { copy(folderCentred = on) } }.windowOnly(),
            SettingItem.Toggle(
                R.string.folder_arrow,
                get = { DrawerExtras.of(it).folderArrow },
                set = { on -> viewModel.editDrawerExtras { copy(folderArrow = on) } },
                subtitle = R.string.folder_arrow_summary
            ).windowOnly(),
            animation
        )
    }

    // Under the name's switch: it enlarges the name, full screen.
    fun largeTitle(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.folder_large_title,
        get = { DrawerExtras.of(it).folderLargeTitle },
        set = { on -> viewModel.editDrawerExtras { copy(folderLargeTitle = on) } },
        subtitle = R.string.folder_large_title_summary
    ).hiddenWhen {
        needsOn(R.string.folder_show_name, !it.folders.folderShowName)
            ?: dependsOn(R.string.folder_mode, pageOpen(FolderLooks.page(it), it) != FolderOpen.IMMERSIVE)
    }.nested()

    private fun SettingItem.windowOnly(): SettingItem =
        hiddenWhen { dependsOn(R.string.folder_mode, pageOpen(FolderLooks.page(it), it) != FolderOpen.WINDOW) }
            .nested()

    // Card and full screen are the old Window and Immersive; Static is the
    // page's look, the folder mode left as it was. Immersive full screen is the
    // page's look with the folder mode full screen, for whatever reads only the
    // mode. grow: the edge, kept as it is but for a reset (FolderOpenResets).
    fun opensWrites(
        prefs: LauncherPrefs,
        open: FolderOpen,
        grow: (FolderLook) -> FolderGrow? = { it.grow }
    ): List<PrefWrite<*>> {
        val look = open.takeIf { it in PAGE_LOOK_OPENS }
        val writes = mutableListOf<PrefWrite<*>>(
            PartWrite.extras(prefs) { copy(folderPage = folderPage.copy(open = look, grow = grow(folderPage))) }
        )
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
        null -> if (prefs.folders.folderMode == FolderMode.IMMERSIVE) FolderOpen.FULL_SCREEN else FolderOpen.WINDOW
    }

    // Nebula (F3): which folders have settings of their own, and a way to
    // put them all back to the Folders page's, with Undo. A card alone, as it
    // is about those folders, not the page's groups.
    fun ownStyles(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions): SettingItem =
        SettingItem.Row(
            R.string.folder_own_styles_reset,
            subtitle = { ListWords.join(context, ownNames(context, viewModel)) },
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
}

// Nebula: the folders with settings of their own, the home screen's first. A
// drawer folder is named with the tab or folder it is in, which tells two of
// one name apart.
private fun ownNames(context: Context, viewModel: LauncherViewModel): List<String> {
    val own = viewModel.ownFolderLooks()
    val groups = viewModel.drawerGroups()
    val home = viewModel.state.value.model.items.filter { it.id in own.home }.map { it.label }
    val drawer = groups.filter { it.id in own.drawer }.map { FolderPlaces.fullName(it, groups) }
    return (home + drawer).map { it.ifBlank { context.getString(R.string.folder) } }
}
