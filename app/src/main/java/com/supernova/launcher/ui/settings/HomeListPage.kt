package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.modes.AppRowLook
import com.supernova.launcher.modes.HomeList
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.HomePieceLabels
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.modes.LettersLook
import com.supernova.launcher.modes.ListGrow
import com.supernova.launcher.modes.RowSwipe
import com.supernova.launcher.ui.LabelFont
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the A-Z list's page, a group per piece of it, and Labs' rows that
// turn the launcher modes on and choose one.
class HomeListPage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions,
    colorRow: BorderSettings.ColorRow
) {

    private val items = HomeListItems(context, viewModel, actions, colorRow)

    fun section(): SettingsSection = SettingsSection(
        R.string.home_list,
        listOf(
            SettingItem.Preview(PreviewKind.LIST)
        ) + layout() + items.backgrounds() + favorites() + allApps() + letters() + swipes()
    )

    // In Labs: the switch, the mode, and the pages of those with one.
    fun labs(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.launcher_modes),
        SettingItem.Toggle(
            R.string.launcher_modes_use,
            get = { HomeScreens.of(it).experimental },
            set = { on -> use(experimental = on) },
            subtitle = R.string.launcher_modes_summary
        ),
        items.choice(
            R.string.launcher_mode, LauncherMode.entries, { HomeScreens.of(it).mode }, HomePieceLabels::of
        ) { use(mode = it) }.waitsOn(R.string.launcher_modes_use, ::off),
        SettingItem.Row(
            R.string.home_list_settings, onClick = { actions.openSection(R.string.home_list) }
        ).waitsOn(R.string.launcher_modes_use, ::off),
        SettingItem.Row(
            R.string.mode_index_settings, onClick = { actions.openSection(R.string.action_index_search) }
        ).waitsOn(R.string.launcher_modes_use, ::off),
        SettingItem.Row(
            R.string.mode_restore,
            subtitle = { context.getString(R.string.mode_restore_summary) },
            onClick = viewModel::restorePieces,
            look = SettingItem.RowLook(end = 0)
        ).waitsOn(R.string.launcher_mode) { HomeScreens.mode(it) == LauncherMode.GRID }
    )

    private fun off(prefs: LauncherPrefs): Boolean = !HomeScreens.of(prefs).experimental

    private fun use(
        experimental: Boolean = HomeScreens.of(viewModel.state.value.prefs).experimental,
        mode: LauncherMode = HomeScreens.of(viewModel.state.value.prefs).mode
    ) = viewModel.setLauncherMode(experimental, mode)

    private fun layout(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_layout),
        items.dp(R.string.list_margin_side, 0..MARGIN_SIDE_MAX, { it.marginSide }) { copy(marginSide = it) },
        items.choice(
            R.string.label_font, listOf<LabelFont?>(null) + LabelFont.entries,
            { prefs -> of(prefs).font.takeIf { it.isNotEmpty() }?.let(LabelFont::fromName) },
            { font -> font?.let { EnumLabels.of(it) } ?: R.string.list_font_labels }
        ) { items.edit { copy(font = it?.name.orEmpty()) } },
        items.toggle(R.string.label_shadow, { it.textShadow }) { copy(textShadow = it) },
        SettingItem.Toggle(
            R.string.list_dock,
            get = { of(it).dock },
            set = viewModel::setListDock,
            subtitle = R.string.list_dock_summary
        )
    )

    private fun favorites(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.list_favorites),
        SettingItem.Row(
            R.string.list_favorites_edit,
            subtitle = { prefs ->
                val count = of(prefs).favorites.orEmpty().size
                context.resources.getQuantityString(R.plurals.list_favorites_count, count, count)
            },
            onClick = actions.editFavorites
        ),
        items.choice(R.string.list_grow, ListGrow.entries, { of(it).grow }, ::label) {
            items.edit { copy(grow = it) }
        },
        items.choice(R.string.list_favorites_layout, listOf(false, true), { of(it).favoriteGrid }, ::layoutLabel) {
            items.edit { copy(favoriteGrid = it) }
        },
        items.number(R.string.grid_cols, COLUMNS, { it.favoriteColumns }) { copy(favoriteColumns = it) }
            .favoritesAs(grid = true)
    ) + rows({ it.favoriteRows }) { copy(favoriteRows = it) }.map { it.favoritesAs(grid = false) } +
        rows({ it.favoriteTiles }) { copy(favoriteTiles = it) }.map { it.favoritesAs(grid = true) }

    private fun allApps(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.list_all_apps),
        SettingItem.Toggle(
            R.string.list_all_apps_under,
            get = { of(it).allApps },
            set = { on -> items.edit { copy(allApps = on) } },
            subtitle = R.string.list_all_apps_summary
        ),
        items.toggle(R.string.list_headers, { it.headers }) { copy(headers = it) }
            .waitsOn(R.string.list_all_apps_under) { !of(it).allApps },
        items.choice(R.string.list_apps_layout, listOf(false, true), { of(it).grid }, ::layoutLabel) {
            items.edit { copy(grid = it) }
        },
        items.number(R.string.grid_cols, COLUMNS, { it.columns }) { copy(columns = it) }.shownAs(grid = true)
    ) + rows({ it.appRows }) { copy(appRows = it) }.map { it.shownAs(grid = false) } +
        rows({ it.tiles }) { copy(tiles = it) }.map { it.shownAs(grid = true) }

    // How an app's row looks, the same for the favorites and all apps.
    private fun rows(get: (HomeList) -> AppRowLook, put: HomeList.(AppRowLook) -> HomeList): List<SettingItem> {
        fun HomeList.with(change: AppRowLook.() -> AppRowLook) = put(get(this).change())
        return listOf(
            items.toggle(R.string.list_icons, { get(it).icons }) { on -> with { copy(icons = on) } },
            items.dp(R.string.icon_size, ICON_SIZES, { get(it).iconSize }) { v -> with { copy(iconSize = v) } }
                .waitsOn(R.string.list_icons) { !get(of(it)).icons },
            items.toggle(R.string.list_names, { get(it).showsNames }) { on -> with { copy(names = on) } }
                .waitsOn(R.string.list_icons) { !get(of(it)).icons },
            items.sp(R.string.list_name_size, TEXT_SIZES, { get(it).textSize }) { v -> with { copy(textSize = v) } }
                .waitsOn(R.string.list_names) { !get(of(it)).showsNames },
            items.color(R.string.list_color, { get(it).color }) { v -> with { copy(color = v) } },
            items.dp(R.string.list_row_gap, 0..ROW_GAP_MAX, { get(it).gap }) { v -> with { copy(gap = v) } }
        )
    }

    private fun letters(): List<SettingItem> {
        fun HomeList.with(change: LettersLook.() -> LettersLook) = copy(letters = letters.change())
        return listOf(
            SettingItem.Header(R.string.list_letters),
            items.choice(
                R.string.list_letters_side, listOf(true, false), { of(it).letters.onLeft }, ::sideLabel,
                onPick = viewModel::setLettersSide
            ),
            items.color(R.string.list_color, { it.letters.color }) { v -> with { copy(color = v) } },
            items.toggle(R.string.list_letters_hide, { it.letters.autoHide }) { on -> with { copy(autoHide = on) } },
            items.toggle(R.string.list_letters_bubble, { it.letters.bubble }) { on -> with { copy(bubble = on) } },
            items.toggle(R.string.list_letters_haptic, { it.letters.haptic }) { on -> with { copy(haptic = on) } },
            items.toggle(R.string.list_letters_plate, { it.letters.plate }) { on -> with { copy(plate = on) } },
            SurfaceRows.own(context, viewModel, SurfaceId.LETTERS),
            SurfaceRows.colors(context, actions, SurfaceId.LETTERS, R.string.list_letters_colors)
        )
    }

    private fun swipes(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.list_swipes),
        items.choice(R.string.list_swipe_right, RowSwipe.entries, { of(it).swipeRight }, ::label) {
            items.edit { copy(swipeRight = it) }
        },
        items.choice(R.string.list_swipe_left, RowSwipe.entries, { of(it).swipeLeft }, ::label) {
            items.edit { copy(swipeLeft = it) }
        }
    )

    private companion object {
        const val MARGIN_SIDE_MAX = 80
        const val ROW_GAP_MAX = 40
        val TEXT_SIZES = 10..40
        val ICON_SIZES = 20..72
        val COLUMNS = 2..8
    }
}

private fun of(prefs: LauncherPrefs): HomeList = HomeScreens.list(prefs)

// Rows and tiles each keep a look of their own: only the one in use shows.
private fun SettingItem.shownAs(grid: Boolean): SettingItem = hiddenWhen { prefs ->
    SettingItem.HiddenBy(R.string.list_apps_layout, SettingItem.HiddenBy.Needs.OTHER)
        .takeIf { of(prefs).grid != grid }
}

private fun SettingItem.favoritesAs(grid: Boolean): SettingItem = hiddenWhen { prefs ->
    SettingItem.HiddenBy(R.string.list_favorites_layout, SettingItem.HiddenBy.Needs.OTHER)
        .takeIf { of(prefs).favoriteGrid != grid }
}

private fun layoutLabel(grid: Boolean): Int = if (grid) R.string.preview_grid else R.string.style_vertical_list

private fun sideLabel(left: Boolean): Int = if (left) R.string.side_left else R.string.side_right

private fun label(grow: ListGrow): Int = when (grow) {
    ListGrow.TOP -> R.string.tab_bar_top
    ListGrow.CENTER -> R.string.tab_align_center
    ListGrow.BOTTOM -> R.string.tab_bar_bottom
}

private fun label(swipe: RowSwipe): Int = when (swipe) {
    RowSwipe.NONE -> R.string.list_swipe_none
    RowSwipe.MENU -> R.string.list_swipe_menu
    RowSwipe.FAVORITE -> R.string.list_swipe_favorite
    RowSwipe.APP_INFO -> R.string.list_swipe_info
    RowSwipe.HIDE -> R.string.list_swipe_hide
}

// The page's kinds of row, each reading and writing one value of the list.
private class HomeListItems(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions,
    private val colorRow: BorderSettings.ColorRow
) {

    fun edit(change: HomeList.() -> HomeList) =
        viewModel.set(Pref.homeScreens, HomeScreens.withList(viewModel.state.value.prefs, change).homeScreens)

    fun toggle(
        @StringRes title: Int,
        get: (HomeList) -> Boolean,
        set: HomeList.(Boolean) -> HomeList
    ): SettingItem = SettingItem.Toggle(title, get = { get(of(it)) }, set = { on -> edit { set(on) } })

    // What all of it stands on, then the apps' own container on that. The
    // letters' is with the letters.
    fun backgrounds(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.list_panel),
        toggle(R.string.list_panel_show, { it.panel }) { copy(panel = it) },
        toggle(R.string.list_panel_nav, { it.behindNav }) { copy(behindNav = it) }
            .waitsOn(R.string.list_panel_show) { !of(it).panel },
        SurfaceRows.own(context, viewModel, SurfaceId.LIST_PANEL),
        SurfaceRows.colors(context, actions, SurfaceId.LIST_PANEL, R.string.list_panel_colors)
            .waitsOn(R.string.list_panel_show) { !of(it).panel },
        SettingItem.Header(R.string.list_container),
        toggle(R.string.list_container_show, { it.container }) { copy(container = it) },
        SurfaceRows.own(context, viewModel, SurfaceId.LIST_APPS),
        SurfaceRows.colors(context, actions, SurfaceId.LIST_APPS, R.string.list_container_colors)
            .waitsOn(R.string.list_container_show) { !of(it).container }
    )

    fun dp(@StringRes title: Int, range: IntRange, get: (HomeList) -> Int, set: HomeList.(Int) -> HomeList) =
        slider(title, range, get, { context.getString(R.string.list_dp, it) }, set)

    fun sp(@StringRes title: Int, range: IntRange, get: (HomeList) -> Int, set: HomeList.(Int) -> HomeList) =
        slider(title, range, get, { context.getString(R.string.label_size_value, it) }, set)

    fun number(@StringRes title: Int, range: IntRange, get: (HomeList) -> Int, set: HomeList.(Int) -> HomeList) =
        slider(title, range, get, Int::toString, set)

    private fun slider(
        @StringRes title: Int,
        range: IntRange,
        get: (HomeList) -> Int,
        display: (Int) -> String,
        set: HomeList.(Int) -> HomeList
    ): SettingItem = SettingItem.Slider(
        title,
        min = range.first,
        max = range.last,
        get = { get(of(it)) },
        set = { value -> edit { set(value) } },
        display = display,
        preview = { prefs, value -> HomeScreens.withList(prefs) { set(value) } }
    )

    fun color(@StringRes title: Int, get: (HomeList) -> String, set: HomeList.(String) -> HomeList): SettingItem =
        colorRow.build(title, { get(of(it)) }, context.getColor(R.color.onWallpaper)) { picked -> edit { set(picked) } }

    fun <T> choice(
        @StringRes title: Int,
        values: List<T>,
        current: (LauncherPrefs) -> T,
        label: (T) -> Int,
        onPick: (T) -> Unit
    ): SettingItem = SettingItem.Row(
        title,
        subtitle = { context.getString(label(current(it))) },
        onClick = {
            val labels = values.map { context.getString(label(it)) }
            val selected = values.indexOf(current(viewModel.state.value.prefs))
            actions.pickChoice(Choice(title, labels, selected, { onPick(values[it]) }))
        }
    ).resettable(RowReset({ a, b -> current(a) != current(b) }) { onPick(current(it)) })
}
