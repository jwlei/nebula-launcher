package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerBarPlacement
import com.supernova.launcher.ui.DrawerIndexButton
import com.supernova.launcher.ui.IndexButtonPlace
import com.supernova.launcher.ui.DrawerSearchRow
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SearchBarPlacement
import com.supernova.launcher.ui.settings.groups.GroupListBuilder

// Nebula: the pages under Home screen, App drawer and Search, linked at the
// top of their parent page as the main list links its pages: each says how
// it is set now, not what it is about.
class SubPageLinks(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions
) {

    fun desktopBar(): SettingItem = link(R.string.desktop_search_bar, R.drawable.ic_settings_search) {
        // Off in a launcher style that has no bar on its home screen.
        val placement = SearchBarPlacement.onHome(it, SearchBarPrefs.desktopBar(it))
        if (placement == SearchBarPlacement.NONE) off() else on(EnumLabels.offered(placement))
    }

    fun widgets(summary: (LauncherPrefs) -> CharSequence): SettingItem =
        link(R.string.widgets_page, R.drawable.ic_widget, summary)

    fun drawerBar(): SettingItem = link(R.string.drawer_search_bar, R.drawable.ic_settings_search) {
        when (DrawerSearchRow.fieldPlacement(it)) {
            DrawerBarPlacement.TOP -> on(R.string.tab_bar_top)
            DrawerBarPlacement.BOTTOM -> on(R.string.tab_bar_bottom)
            DrawerBarPlacement.HIDDEN -> off()
        }
    }

    // Where the button is: beside the search bar while that holds it, else
    // beside the tabs.
    fun index(): SettingItem = link(R.string.action_index_search, R.drawable.ic_index) {
        val field = DrawerSearchRow.besideField(it)
        val tabs = DrawerSearchRow.besideTabs(it)
        when {
            !DrawerSearchRow.hasIndex(it) -> off()
            field == DrawerIndexButton.START -> on(IndexPlaceRow.label(IndexButtonPlace.BAR_START))
            field == DrawerIndexButton.END -> on(IndexPlaceRow.label(IndexButtonPlace.BAR_END))
            tabs == DrawerIndexButton.START -> on(IndexPlaceRow.label(IndexButtonPlace.TABS_START))
            else -> on(IndexPlaceRow.label(IndexButtonPlace.TABS_END))
        }
    }

    fun drawerDock(): SettingItem = link(R.string.drawer_dock, R.drawable.ic_settings_dock) {
        val dock = DrawerExtras.of(it).dock
        when {
            !dock.enabled -> off()
            dock.perTab -> on(R.string.drawer_dock_per_tab_state)
            else -> on(R.string.drawer_dock_shared_state)
        }
    }

    // Its page is a list of the user's own, with no rows for the settings
    // search to find: it is found here by what is made on it.
    fun drawerGroups(): SettingItem = link(R.string.drawer_tabs_folders, R.drawable.ic_settings_folders) {
        GroupListBuilder(context, viewModel).summary() ?: context.getString(R.string.option_none)
    }.findsInside(
        R.string.new_tab, R.string.new_folder_group, R.string.group_keep_in_list, R.string.group_shown_in
    )

    // The Feed's bar has no page of its own: its row on the Feed page. Off
    // with the feed too, which shows no bar then.
    fun feedBar(): SettingItem = SettingItem.SectionLink(
        R.string.feed_search_bar,
        icon = R.drawable.ic_settings_search,
        subtitle = { if (it.feedEnabled && it.feedShowSearch) context.getString(R.string.mode_on) else off() },
        onClick = { actions.showSurface(R.string.settings_section_feed, R.string.feed_search_show) }
    )

    private fun link(title: Int, icon: Int, state: (LauncherPrefs) -> CharSequence): SettingItem =
        SettingItem.SectionLink(title, icon = icon, subtitle = state, onClick = { actions.openSection(title) })

    private fun on(place: Int): CharSequence = context.getString(R.string.state_on_with, context.getString(place))

    private fun off(): CharSequence = context.getString(R.string.mode_off)
}
