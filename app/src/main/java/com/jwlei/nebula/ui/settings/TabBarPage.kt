package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.DrawerTabAlign
import com.jwlei.nebula.ui.DrawerTabBar
import com.jwlei.nebula.ui.DrawerTabContent
import com.jwlei.nebula.ui.DrawerTabFit
import com.jwlei.nebula.ui.DrawerTabStyle
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.editDrawerExtras

// Nebula: the drawer's tab bar, a page of its own under App drawer: the bar,
// which tabs are on it and the one it opens on, and the swipe between them.
// The tabs themselves are made on Drawer tabs and folders, first here: until
// there is one, the rows about them are left out (DrawerTabRows). Each of the
// two pages leads to the other (link, GroupListRow.TabBar).
internal class TabBarPage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions,
    private val rows: SettingsCatalogue.Rows,
    private val tabRows: DrawerTabRows
) {

    private val tabsOff: (LauncherPrefs) -> Boolean = { !OffSwitch.TAB_BAR.isOn(it) }

    // groups: the link to Drawer tabs and folders. room: those to the space
    // on both sides of the bar, on the App drawer page (DrawerRoomRows).
    fun section(groups: SettingItem, room: List<SettingItem>): SettingsSection = SettingsSection(
        TITLE,
        listOf(SettingItem.Preview(PreviewKind.DRAWER), groups) + bar() + room + tabs() + tabRows.swiping()
    )

    fun link(): SettingItem = SettingItem.SectionLink(
        TITLE,
        icon = R.drawable.ic_settings_tab_bar,
        subtitle = { state(context, it, noTabs = tabRows.noTabs(it) != null) },
        onClick = { actions.openSection(TITLE) }
    )

    private fun bar(): List<SettingItem> = listOf(
        OffSwitch.TAB_BAR.row(context, viewModel, R.string.drawer_tab_bar_shown) { prefs ->
            context.getString(R.string.drawer_tab_bar_hidden_note).takeIf { tabsOff(prefs) }
        },
        // Not under the switch: they are what the page is opened for.
        SettingItem.Header(R.string.group_appearance),
        rows.choice(
            R.string.drawer_tab_bar, DrawerTabBar.entries - DrawerTabBar.NONE,
            { it.drawer.drawerTabBar }, { EnumLabels.of(it) }
        ) { viewModel.set(Pref.drawerTabBar, it) }.hiddenWhen(tabRows.noBar)
            .waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
        rows.choice(
            R.string.tab_mark, DrawerTabStyle.entries,
            { it.drawer.drawerTabStyle }, { EnumLabels.of(it) }
        ) { viewModel.set(Pref.drawerTabStyle, it) }.hiddenWhen(tabRows.noTabs)
            .waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
        rows.choice(
            R.string.drawer_tab_content, DrawerTabContent.entries,
            { it.drawer.drawerTabContent }, { EnumLabels.of(it) }
        ) { viewModel.set(Pref.drawerTabContent, it) }.hiddenWhen(tabRows.noTabs)
            .waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
        rows.choice(
            R.string.drawer_tab_align, DrawerTabAlign.entries,
            { it.drawer.drawerTabAlign }, { EnumLabels.of(it) }
        ) { viewModel.set(Pref.drawerTabAlign, it) }.hiddenWhen(tabRows.noTabs)
            .waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
        rows.choice(
            R.string.drawer_tab_fit, DrawerTabFit.entries,
            { DrawerExtras.of(it).tabFit }, { EnumLabels.of(it) }
        ) { viewModel.editDrawerExtras { copy(tabFit = it) } }.hiddenWhen(tabRows.noTabs)
            .waitsOn(R.string.drawer_tab_bar_shown, tabsOff).searchableBy(R.string.drawer_tab_fit_keywords)
    )

    private fun tabs(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_tabs_header),
        SettingItem.Toggle(
            R.string.drawer_work_tab,
            get = { it.drawer.drawerWorkTab },
            set = { viewModel.set(Pref.drawerWorkTab, it) },
            // Only the work profile decides: a pref clause here showed the switch
            // on phones without one, where turning it off hid it for good.
            visibleIf = { viewModel.hasWorkApps() }
        ).waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
        SettingItem.Row(
            R.string.drawer_default_tab,
            // Stored by the tab's group id; shown by its name.
            subtitle = { prefs -> DefaultTabPick.of(context, viewModel, prefs).run { label(current) } },
            onClick = {
                val pick = DefaultTabPick.of(context, viewModel)
                rows.pick(
                    R.string.drawer_default_tab, pick.options, pick.options.indexOf(pick.current), pick::label
                ) { viewModel.set(Pref.drawerDefaultTab, it) }
            }
        ).resettable(
            RowReset.of({ DefaultTabPick.of(context, viewModel, it).current }) {
                viewModel.set(Pref.drawerDefaultTab, it)
            }
            // As on a tab's own page (GroupWaits).
        ).hiddenWhen(tabRows.noOwnTabs).blockedWhen {
            R.string.needs_no_remembered_tab.takeIf { _ -> it.drawer.drawerRememberPosition }
        }.waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
        SettingItem.Toggle(
            R.string.drawer_hide_all_tab,
            get = { it.drawer.drawerHideAllTab },
            set = { viewModel.set(Pref.drawerHideAllTab, it) },
            subtitle = R.string.drawer_hide_all_tab_about
        ).hiddenWhen(tabRows.noOwnTabs).waitsOn(R.string.drawer_tab_bar_shown, tabsOff),
        NewAppsRow.of(context, viewModel, rows).waitsOn(R.string.drawer_tab_bar_shown, tabsOff)
        // Swipe between tabs, and past the last. Whether a tab's apps also
        // stay in All is the tab's own choice (Keep apps in main app tab).
    )

    companion object {
        val TITLE = R.string.group_tab_bar

        // How the bar is set, for the links to it: "Top · Bubble · Label".
        fun state(context: Context, prefs: LauncherPrefs, noTabs: Boolean): String =
            stateOf(prefs, noTabs).joinToString(context.getString(R.string.separator), transform = context::getString)

        internal fun stateOf(prefs: LauncherPrefs, noTabs: Boolean): List<Int> = when {
            prefs.drawer.drawerTabBar == DrawerTabBar.NONE -> listOf(R.string.mode_off)
            noTabs -> listOf(R.string.tab_bar_empty)
            else -> listOf(
                EnumLabels.of(prefs.drawer.drawerTabBar), EnumLabels.of(prefs.drawer.drawerTabStyle),
                EnumLabels.of(prefs.drawer.drawerTabContent)
            )
        }
    }
}
