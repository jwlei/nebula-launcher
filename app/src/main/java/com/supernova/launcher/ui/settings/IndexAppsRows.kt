package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.GridLimits
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: how a letter's apps are set out (IndexApps), on Search by index's
// page: as the app drawer's until that is switched off, then with the
// drawer's own options.
class IndexAppsRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    pickChoice: (Choice) -> Unit,
    private val offerUndo: ((LauncherPrefs) -> List<com.supernova.launcher.data.PrefWrite<*>>) -> Unit = {}
) {

    private val items = IndexAppItems(context, viewModel, pickChoice)

    // On Hidden & private apps, among the other places hidden apps show.
    fun alwaysHidden(): SettingItem = SettingItem.Toggle(
        R.string.index_show_hidden,
        subtitle = R.string.index_always_hidden_summary,
        get = SurfaceSpacing::alwaysFindsHidden,
        set = { on -> viewModel.editIndexRoom { it.copy(alwaysHidden = on) } }
    ).searchableBy(R.string.index_always_hidden)

    // labels: the rows that customize the labels, as every page has them.
    fun rows(labels: List<SettingItem>): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.index_apps_match,
            get = { IndexApps.of(it) == null },
            set = { match ->
                val prefs = viewModel.state.value.prefs
                if (match) {
                    items.save(IndexApps.withOwn(prefs, false))
                } else {
                    val start = OverrideStart.index(prefs)
                    viewModel.setAll(start.writes)
                    start.undo?.let(offerUndo)
                }
            }
        ),
        items.choice(
            R.string.index_apps_style, listOf(DrawerStyle.VERTICAL_GRID, DrawerStyle.VERTICAL_LIST),
            { it.style }, { EnumLabels.of(it) }
        ) { copy(style = it) }.ownOnly(),
        // Custom comes from a drag in the drawer, not from here.
        items.choice(R.string.drawer_sort, DrawerSort.entries - DrawerSort.CUSTOM, { it.sort }, { EnumLabels.of(it) }) {
            copy(sort = it)
        }
            .ownOnly(),
        items.count(
            R.string.index_apps_columns, GridLimits.drawerColumns(viewModel.state.value.prefs), { it.columns }
        ) { copy(columns = it) }.gridOnly(),
        // Nothing to share out in a panel that fits its apps.
        items.count(
            R.string.index_apps_rows, GridLimits.drawerRows(viewModel.state.value.prefs), { it.rows },
            R.string.index_apps_rows_note
        ) { copy(rows = it) }.gridOnly()
            .waitsOn(R.string.index_fixed_size) { !SurfaceSpacing.index(it).fixedSize },
        items.slider(
            R.string.drawer_icon_scale, IndexAppItems.Bar(IndexApps.ICON_MIN..IndexApps.ICON_MAX, ICON_STEP),
            { it.iconSize },
            { context.getString(R.string.opacity_percent, it) }
        ) { copy(iconSize = it) }.ownOnly(),
        items.padding(R.string.drawer_padding_h, { it.paddingH }) { copy(paddingH = it) }.ownOnly(),
        items.padding(R.string.drawer_padding_v, { it.paddingV }) { copy(paddingV = it) }.ownOnly(),
        SettingItem.Toggle(
            R.string.drawer_labels,
            get = { IndexApps.stored(it).labels },
            set = { on -> items.edit { copy(labels = on) } }
        ).gridOnly()
    ) + labels + SettingItem.Toggle(
        R.string.label_even_rows,
        subtitle = R.string.label_even_rows_summary,
        get = { IndexApps.stored(it).evenRows },
        set = { on -> items.edit { copy(evenRows = on) } }
    ).hiddenWhen { labelsHidden(it) ?: notGrid(it) }.nested().blockedWhen {
        R.string.needs_two_line_labels_icons.takeIf { _ -> LabelStyler.singleLineFor(LabelContext.INDEX, it) }
    }

    // What hides the rows about the labels: a list always shows its own.
    fun labelsHidden(prefs: LauncherPrefs): SettingItem.HiddenBy? = follows(prefs) ?: SettingItem.HiddenBy(
        R.string.drawer_labels, SettingItem.HiddenBy.Needs.ON
    ).takeIf { IndexApps.stored(prefs).let { !it.labels && it.style != DrawerStyle.VERTICAL_LIST } }

    private fun follows(prefs: LauncherPrefs): SettingItem.HiddenBy? =
        SettingItem.HiddenBy(R.string.index_apps_match, SettingItem.HiddenBy.Needs.OFF)
            .takeIf { IndexApps.of(prefs) == null }

    private fun notGrid(prefs: LauncherPrefs): SettingItem.HiddenBy? =
        SettingItem.HiddenBy(R.string.index_apps_style, SettingItem.HiddenBy.Needs.OTHER)
            .takeIf { IndexApps.stored(prefs).style == DrawerStyle.VERTICAL_LIST }

    private fun SettingItem.ownOnly(): SettingItem = hiddenWhen(::follows).nested()

    private fun SettingItem.gridOnly(): SettingItem = hiddenWhen { follows(it) ?: notGrid(it) }.nested()

    private companion object {
        const val ICON_STEP = 5
    }
}
