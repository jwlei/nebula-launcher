package com.jwlei.nebula.ui.settings

import android.app.Activity
import android.content.Context
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.TopRowPlace
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.TopRowExcludedPicker
import com.jwlei.nebula.ui.editTopRow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Nebula: App drawer > Layout, under Favorites row: which tabs have it, which
// end of the drawer it is at, whether its pinned apps are in the app list as
// well, whether recently opened apps fill the places the
// pinned apps leave (off, the row is the pins alone), and the apps Don't
// suggest keeps out of them (data/TopRowPins).
internal object DrawerTopRowPinsRows {

    // On the All tab alone, or a row of its own on every tab.
    fun showOn(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem = rows.choice(
        R.string.drawer_top_row_show_on, listOf(false, true), { DrawerExtras.of(it).topRow.perTab },
        { if (it) R.string.drawer_top_row_every_tab else R.string.badged_apps_all },
        subtitle = { prefs ->
            val (choice, how) = if (DrawerExtras.of(prefs).topRow.perTab) {
                R.string.drawer_top_row_every_tab to R.string.drawer_top_row_every_tab_how
            } else {
                R.string.badged_apps_all to R.string.drawer_top_row_all_how
            }
            context.getString(choice) + context.getString(R.string.separator) + context.getString(how)
        }
    ) { viewModel.editTopRow { copy(perTab = it) } }
        .describedBy(R.string.drawer_top_row_every_tab_how).searchableBy(R.string.drawer_favorites_row)
        .hiddenWhen { rowOff(it) }.nested()

    // Over the app list, or at the drawer's foot (data/TopRowPlace).
    fun place(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem = rows.choice(
        R.string.drawer_top_row_position, TopRowPlace.entries, { DrawerExtras.of(it).topRow.place }, ::label,
        subtitle = { prefs ->
            val low = TopRowPlace.atBottom(prefs)
            context.getString(if (low) R.string.tab_bar_bottom else R.string.tab_bar_top) +
                context.getString(R.string.separator) +
                context.getString(if (low) R.string.drawer_top_row_bottom_how else R.string.drawer_top_row_top_how)
        }
    ) { viewModel.editTopRow { copy(place = it) } }
        .describedBy(R.string.drawer_top_row_bottom_how).searchableBy(R.string.drawer_favorites_row)
        .hiddenWhen { rowOff(it) }.nested()

    private fun label(place: TopRowPlace): Int =
        if (place == TopRowPlace.BOTTOM) R.string.tab_bar_bottom else R.string.tab_bar_top

    // As a tab's or a folder's Keep its apps in the main list too.
    fun keep(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.drawer_top_row_keep,
        get = { DrawerExtras.of(it).topRow.keepInList },
        set = { viewModel.editTopRow { copy(keepInList = it) } },
        subtitle = R.string.drawer_top_row_keep_summary
    ).searchableBy(R.string.drawer_favorites_row).hiddenWhen { rowOff(it) }.nested()

    fun fill(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.drawer_top_row_fill,
        get = { DrawerExtras.of(it).topRow.fill },
        set = { viewModel.editTopRow { copy(fill = it) } },
        subtitle = R.string.drawer_top_row_fill_summary
    ).searchableBy(R.string.drawer_favorites_row).hiddenWhen { rowOff(it) }.nested()

    // The way back from an app's Don't suggest: the apps it holds, ticked.
    fun excluded(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Row(
        R.string.drawer_top_row_excluded,
        subtitle = { prefs ->
            val count = DrawerExtras.of(prefs).topRow.excluded.size
            if (count == 0) {
                context.getString(R.string.option_none)
            } else {
                context.resources.getQuantityString(R.plurals.custom_icon_apps, count, count)
            }
        },
        onClick = { pick(context, viewModel) }
    ).resettable(
        RowReset.of({ DrawerExtras.of(it).topRow.excluded }) { viewModel.editTopRow { copy(excluded = it) } }
    ).searchableBy(R.string.drawer_favorites_row).hiddenWhen {
        rowOff(it) ?: needsOn(R.string.drawer_top_row_fill, !DrawerExtras.of(it).topRow.fill)
    }.nested()

    private fun rowOff(prefs: com.jwlei.nebula.data.LauncherPrefs) =
        needsOn(R.string.drawer_favorites_row, !prefs.drawer.drawerFrequentRow)

    // Tapped before the app list has come, it opens as that comes.
    private fun pick(context: Context, viewModel: LauncherViewModel) {
        val activity = context as? Activity ?: return
        if (viewModel.state.value.apps.isNotEmpty()) {
            TopRowExcludedPicker.show(activity, viewModel)
        } else {
            (activity as? LifecycleOwner)?.lifecycleScope?.launch {
                viewModel.state.first { it.apps.isNotEmpty() }
                TopRowExcludedPicker.show(activity, viewModel)
            }
        }
    }
}
