package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.modes.AppRowLook
import com.supernova.launcher.modes.HomeList
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LetterScroll
import com.supernova.launcher.modes.LettersLook
import com.supernova.launcher.modes.ListGrow
import com.supernova.launcher.modes.SearchLook
import com.supernova.launcher.ui.DrawerLetters
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.LabelFont
import com.supernova.launcher.ui.LetterPlace
import com.supernova.launcher.ui.OwnFont
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the List style's pages, one to a card on the main list
// (LauncherStyleMenu): its layout and apps, its backgrounds, its letters and
// search button, and how it scrolls and swipes. Each has the list's preview,
// and the first ends with links to the rest (ListPageLinks).
class HomeListPage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions,
    colorRow: BorderSettings.ColorRow
) {

    private val items = HomeListItems(context, viewModel, actions, colorRow)

    // Settings in the list's own menu opens the first page alone, on any
    // home screen the list stands on: the rest are reached from there.
    private val morePages: List<SettingItem> =
        listOf(SettingItem.Header(R.string.list_more_pages)) + ListPageLinks(actions, context::getString).others()

    private val swipes: List<SettingItem> = listOf(SettingItem.Header(R.string.list_swipes)) +
        ListSwipeRows({ viewModel.state.value.prefs }, actions.pickChoice, context::getString, items::edit).rows()

    fun sections(): List<SettingsSection> = listOf(
        page(R.string.home_list, layout() + favorites() + allApps() + morePages),
        page(BACKGROUNDS, items.backgrounds()),
        page(LETTERS, letters() + search()),
        page(BEHAVIOR, scrolling() + swipes)
    ).onEach { section ->
        section.items.filterNot { it is SettingItem.Preview }.forEach { it.shownWithList(viewModel) }
    }

    // C3: the labels' font, or any font, Custom always among them.
    private fun font(): SettingItem {
        val fonts = listOf<LabelFont?>(null) + CustomFont.offered
        val current = { prefs: com.supernova.launcher.data.LauncherPrefs ->
            of(prefs).font.takeIf { it.isNotEmpty() }?.let(LabelFont::fromName)
        }
        val name = { font: LabelFont? ->
            font?.let { CustomFont.label(context, it) } ?: context.getString(R.string.list_font_labels)
        }
        return SettingItem.Row(
            R.string.label_font,
            subtitle = { name(current(it)) },
            onClick = {
                val now = current(viewModel.state.value.prefs)
                actions.pickChoice(
                    Choice(R.string.label_font, fonts.map(name), fonts.indexOf(now), onPick = { index ->
                        val font = fonts[index]
                        CustomFont.pick(context, actions, font, now) {
                            items.edit { copy(font = font?.name.orEmpty()) }
                        }
                    })
                )
            }
        )
    }

    private fun layout(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_layout),
        // Nebula (I1): its room, folded; each list's space between apps is
        // in its own row look (rows).
        SettingsFold.head(R.string.padding_margins) {
            SettingsFold.named(context, R.string.spacing_side to of(it).marginSide)
        },
        items.dp(R.string.list_margin_side, 0..MARGIN_SIDE_MAX, { it.marginSide }) { copy(marginSide = it) }.nested(),
        font(),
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
        ).blockedWhen(::underLock),
        items.toggle(R.string.list_headers, { it.headers }) { copy(headers = it) }
            .waitsOn(R.string.list_all_apps_under) { !of(it).allApps }.blockedWhen(::underLock),
        // On its own: a letter also stands over its apps when it is slid to,
        // with or without one over each group.
        items.sp(R.string.letter_heading_size, HEADING_SIZES, { it.headingSp }) { copy(headingSp = it) },
        items.choice(
            R.string.letter_sort, DrawerSort.entries - DrawerSort.CUSTOM, { of(it).letterSort }, { EnumLabels.of(it) }
        ) { items.edit { copy(letterSort = it) } },
        letterFirstRow(
            context::getString,
            get = { of(it).letterFirst },
            put = { prefs, first -> HomeScreens.withList(prefs) { copy(letterFirst = first) } },
            save = { first -> items.edit { copy(letterFirst = first) } }
        ).whileRanked { of(it).letterSort },
        letterLineRow(get = { of(it).letterLine }, save = { on -> items.edit { copy(letterLine = on) } })
            .whileSomeFirst({ of(it).letterSort }, { of(it).letterFirst }),
        items.choice(R.string.list_apps_layout, listOf(false, true), { of(it).grid }, ::layoutLabel) {
            items.edit { copy(grid = it) }
        },
        items.number(R.string.grid_cols, COLUMNS, { it.columns }) { copy(columns = it) }.shownAs(grid = true)
    ) + rows({ it.appRows }) { copy(appRows = it) }.map { it.shownAs(grid = false) } +
        rows({ it.tiles }) { copy(tiles = it) }.map { it.shownAs(grid = true) }

    // How an app's row looks, the same for the favorites and all apps.
    private fun rows(get: (HomeList) -> AppRowLook, put: HomeList.(AppRowLook) -> HomeList): List<SettingItem> {
        fun HomeList.with(change: AppRowLook.() -> AppRowLook) = put(get(this).change())
        // Nebula (I2): folded, under the list's own rows.
        return SettingsFold.of(R.string.list_app_look, summary = { null }, rows = listOf(
            items.toggle(R.string.list_icons, { get(it).icons }) { on -> with { copy(icons = on) } },
            items.dp(R.string.icon_size, ICON_SIZES, { get(it).iconSize }) { v -> with { copy(iconSize = v) } }
                .waitsOn(R.string.list_icons) { !get(of(it)).icons },
            items.toggle(R.string.list_names, { get(it).showsNames }) { on -> with { copy(names = on) } }
                .waitsOn(R.string.list_icons) { !get(of(it)).icons },
            items.sp(R.string.list_name_size, TEXT_SIZES, { get(it).textSize }) { v -> with { copy(textSize = v) } }
                .waitsOn(R.string.list_names) { !get(of(it)).showsNames },
            items.color(R.string.list_text_color, { get(it).color }) { v -> with { copy(color = v) } },
            items.dp(R.string.list_row_gap, 0..ROW_GAP_MAX, { get(it).gap }) { v -> with { copy(gap = v) } }
        ))
    }

    private fun letters(): List<SettingItem> {
        fun HomeList.with(change: LettersLook.() -> LettersLook) = copy(letters = letters.change())
        return listOf(
            SettingItem.Header(R.string.list_letters),
            items.color(R.string.list_letter_color, { it.letters.color }) { v -> with { copy(color = v) } },
            items.color(R.string.list_mark_color, { it.letters.markColor }) { v -> with { copy(markColor = v) } },
            items.dp(R.string.list_letters_width, LETTERS_WIDTH, { it.letters.width }) { v ->
                with { copy(width = v) }
            },
            items.choice(
                R.string.letters_side, listOf(true, false), { of(it).letters.onLeft }, ::sideLabel,
                onPick = viewModel::setLettersSide
            ),
            items.toggle(R.string.letters_hide, { it.letters.autoHide }, R.string.letters_hide_summary) { on ->
                with { copy(autoHide = on) }
            },
            // Letters that hide have none, not even while they show (LettersPiece).
            items.toggle(R.string.list_letters_plate, { it.letters.plate }) { on -> with { copy(plate = on) } }
                .hiddenWhen { needsOff(R.string.letters_hide, of(it).letters.autoHide) }
            // The rest draw the search button as well as the letters.
        ) + items.surface(SurfaceId.LETTERS, R.string.list_letters_colors)
    }

    // The button under the letters: the LETTERS surface's colours unless it
    // is given its own.
    private fun search(): List<SettingItem> {
        fun HomeList.with(change: SearchLook.() -> SearchLook) = copy(search = search.change())
        fun SettingItem.whileShown() = waitsOn(R.string.list_search_show) { !of(it).search.shown }
        return listOf(
            SettingItem.Header(R.string.list_search),
            items.toggle(R.string.list_search_show, { it.search.shown }) { on -> with { copy(shown = on) } },
            items.color(R.string.list_search_color, { it.search.color }) { v -> with { copy(color = v) } }
                .whileShown(),
            items.color(R.string.list_search_icon_color, { it.search.iconColor }) { v -> with { copy(iconColor = v) } }
                .whileShown()
        )
    }

    // What the list and its letters do under a finger; how the letters look
    // is on their own page.
    private fun scrolling(): List<SettingItem> {
        fun HomeList.with(change: LettersLook.() -> LettersLook) = copy(letters = letters.change())
        return listOf(
            SettingItem.Header(R.string.list_scrolling),
            SettingItem.Toggle(
                R.string.list_scrolls,
                get = { !of(it).scrollLock },
                set = { on -> items.edit { copy(scrollLock = !on) } },
                subtitle = R.string.list_scrolls_summary
            ),
            // A locked list only snaps.
            items.choice(
                R.string.list_letter_scroll, LetterScroll.entries, { of(it).letterScroll }, ::label
            ) { items.edit { copy(letterScroll = it) } }.waitsOn(R.string.list_scrolls) { of(it).scrollLock },
            // One letter's apps alone stand beside the finger.
            items.choice(R.string.letter_place, LetterPlace.entries, { of(it).letterPlace }, { EnumLabels.of(it) }) {
                items.edit { copy(letterPlace = it) }
            }.hiddenWhen {
                needsOn(R.string.list_scrolls, of(it).scrollLock)
                    ?: dependsOn(R.string.list_letter_scroll, of(it).letterScroll != LetterScroll.SMOOTH)
            }.nested(),
            items.toggle(R.string.letters_bubble, { it.letters.bubble }) { on -> with { copy(bubble = on) } },
            items.toggle(R.string.letters_vibrate, { it.letters.haptic }) { on -> with { copy(haptic = on) } }
        )
    }

    companion object {
        // The pages after the first, which is R.string.home_list.
        val BACKGROUNDS = R.string.list_page_backgrounds
        val LETTERS = R.string.list_page_letters
        val BEHAVIOR = R.string.list_page_behavior

        private const val MARGIN_SIDE_MAX = 80
        private const val ROW_GAP_MAX = 40
        private val TEXT_SIZES = 10..40
        private val HEADING_SIZES = DrawerLetters.HEADING_MIN..DrawerLetters.HEADING_MAX
        private val ICON_SIZES = 20..72
        private val COLUMNS = 2..8
        private val LETTERS_WIDTH = 32..120
    }
}

private fun of(prefs: LauncherPrefs): HomeList = HomeScreens.list(prefs)

// Why the rows about all apps in the list do nothing: they start below the
// favorites, which fill the list, and it doesn't scroll. With no favorites the
// first of them still show.
private fun underLock(prefs: LauncherPrefs): Int? =
    R.string.needs_list_scrolls.takeIf { of(prefs).scrollLock && !of(prefs).favorites.isNullOrEmpty() }

// One of the pages: the list's preview over its rows.
private fun page(@StringRes title: Int, rows: List<SettingItem>) =
    SettingsSection(title, listOf(SettingItem.Preview(PreviewKind.LIST)) + rows)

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
    ListGrow.CENTER -> R.string.folder_grow_center
    ListGrow.BOTTOM -> R.string.tab_bar_bottom
}

private fun label(scroll: LetterScroll): Int = when (scroll) {
    LetterScroll.SNAP -> R.string.list_letter_scroll_snap
    LetterScroll.SMOOTH -> R.string.list_letter_scroll_smooth
}

// The page's kinds of row, each reading and writing one value of the list.
private class HomeListItems(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions,
    private val colorRow: BorderSettings.ColorRow
) {
    private val template = SurfaceTemplate(context, viewModel, actions)

    fun edit(change: HomeList.() -> HomeList) =
        viewModel.set(Pref.homeScreens, HomeScreens.withList(viewModel.state.value.prefs, change).homeScreens)

    fun toggle(
        @StringRes title: Int,
        get: (HomeList) -> Boolean,
        @StringRes subtitle: Int = 0,
        set: HomeList.(Boolean) -> HomeList
    ): SettingItem =
        SettingItem.Toggle(title, get = { get(of(it)) }, set = { on -> edit { set(on) } }, subtitle = subtitle)

    // What all of it stands on, then the apps' own container on that. The
    // letters' is with the letters.
    fun backgrounds(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.list_panel),
        toggle(R.string.list_panel_show, { it.panel }) { copy(panel = it) },
        toggle(R.string.list_panel_nav, { it.behindNav }) { copy(behindNav = it) }
            .waitsOn(R.string.list_panel_show) { !of(it).panel }
    ) + surface(
        SurfaceId.LIST_PANEL, R.string.list_panel_colors, R.string.surface_same_as_list_panel
    ) { it.waitsOn(R.string.list_panel_show) { prefs -> !of(prefs).panel } } + listOf(
        SettingItem.Header(R.string.list_container),
        toggle(R.string.list_container_show, { it.container }) { copy(container = it) }
    ) + surface(
        SurfaceId.LIST_APPS, R.string.list_container_colors, R.string.surface_same_as_list_container
    ) { it.waitsOn(R.string.list_container_show) { prefs -> !of(prefs).container } }

    // Nebula: one of the list's surfaces on the template (SurfaceTemplate):
    // whose style it wears, its colours, named apart on a page of several,
    // and its border. No corner or room rows: the list sets their shape and
    // room itself. drawn: what they all wait on, a background that is off by
    // default: without it the first two did nothing either.
    fun surface(
        surface: SurfaceId,
        @StringRes colors: Int,
        @StringRes sameAs: Int = SameAsTitles.of(surface),
        drawn: (SettingItem) -> SettingItem = { it }
    ): List<SettingItem> = (
        template.whose(surface, sameAs) + template.look(
            surface, colorRow, SurfaceTemplate.Own(parts = emptySet()),
            SurfaceRows.colors(context, actions, surface, colors)
        )
        ).map(drawn)

    fun dp(@StringRes title: Int, range: IntRange, get: (HomeList) -> Int, set: HomeList.(Int) -> HomeList) =
        slider(title, range, get, { context.getString(R.string.padding_dp_value, it) }, set)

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
