package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.DrawerIndexButton
import com.supernova.launcher.ui.DrawerSearchRow
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.DrawerTabSet
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: what the App drawer page's rows about its tabs wait for, as most do
// nothing until the drawer has a tab, and the rows about swiping from one to
// the next. has: what there is to put on tabs now.
internal class DrawerTabRows(
    private val has: () -> DrawerTabSet.Has,
    private val write: (PrefWrite<*>) -> Unit
) {

    constructor(viewModel: LauncherViewModel) : this(
        has = {
            DrawerTabSet.Has(
                groups = viewModel.drawerTabGroups().isNotEmpty(), work = viewModel.hasWorkApps(),
                private = DrawerTabSet.shows(viewModel.privateSpace())
            )
        },
        write = { viewModel.setAll(listOf(it)) }
    )

    // No tab but All: tabs are made on the page these rows then name.
    val noTabs: (LauncherPrefs) -> SettingItem.HiddenBy? = { _ ->
        val tabs = has()
        dependsOn(R.string.drawer_tabs_folders, !tabs.groups && !tabs.work)
    }

    // For the rows about the person's own tabs: the work profile's isn't one.
    val noOwnTabs: (LauncherPrefs) -> SettingItem.HiddenBy? = { _ ->
        dependsOn(R.string.drawer_tabs_folders, !has().groups)
    }

    // The bar's place is also that of the Search by index button alone in the
    // tabs' row, and of the private tab that horizontal pages keep.
    val noBar: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
        val button = DrawerSearchRow.besideTabs(prefs) != DrawerIndexButton.OFF
        val privateTab = has().private && prefs.drawerStyle == DrawerStyle.PAGED_GRID
        noTabs(prefs).takeUnless { button || privateTab }
    }

    // Swipe between tabs is Supernova's Isolate tabs the other way round: it
    // shows and writes the opposite of what is stored, so a setup from before
    // reads as it did. Swiping past the last tab lands on the first (#234).
    // Neither is for the paged style, where a sideways swipe turns a page.
    fun swiping(): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.drawer_tabs_swipe,
            get = { !it.drawerTabsNoSwipe },
            set = { on -> write(PrefWrite(Pref.drawerTabsNoSwipe, !on)) },
            subtitle = R.string.drawer_tabs_swipe_summary
        ).hiddenWhen(::inPages),
        SettingItem.Toggle(
            R.string.drawer_tabs_loop,
            get = { it.drawerTabsLoop },
            set = { on -> write(PrefWrite(Pref.drawerTabsLoop, on)) },
            subtitle = R.string.drawer_tabs_loop_summary
        ).hiddenWhen { inPages(it) ?: needsOn(R.string.drawer_tabs_swipe, it.drawerTabsNoSwipe) }.nested()
    ).map { row ->
        row.hiddenWhen(noTabs).waitsOn(R.string.drawer_tab_bar_shown) { !OffSwitch.TAB_BAR.isOn(it) }
    }

    private fun inPages(prefs: LauncherPrefs) =
        dependsOn(R.string.drawer_style, prefs.drawerStyle == DrawerStyle.PAGED_GRID)
}
