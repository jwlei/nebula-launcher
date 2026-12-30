package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerDockTabs
import com.jwlei.nebula.ui.DrawerIndexButton
import com.jwlei.nebula.ui.DrawerPageTabs
import com.jwlei.nebula.ui.DrawerSearchRow
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.DrawerTabSet
import com.jwlei.nebula.ui.DrawerTabsRow
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.editDrawerExtras
import com.jwlei.nebula.ui.newApps

// Nebula: what the App drawer page's rows about its tabs wait for, as most do
// nothing until the drawer has a tab, and the rows about swiping from one to
// the next. has: what there is to put on tabs now; paged: whether the drawer
// is in horizontal pages now.
internal class DrawerTabRows(
    private val has: () -> DrawerTabSet.Has,
    private val groups: () -> List<String>,
    private val paged: () -> Boolean,
    private val text: (Int) -> CharSequence,
    private val edit: (DrawerExtras.() -> DrawerExtras) -> Unit,
    private val write: (PrefWrite<*>) -> Unit
) {

    constructor(context: Context, viewModel: LauncherViewModel) : this(
        has = {
            DrawerTabSet.Has(
                groups = viewModel.drawerTabGroups().isNotEmpty(), work = viewModel.hasWorkApps(),
                private = DrawerTabSet.shows(viewModel.privateSpace()), new = viewModel.newApps().isNotEmpty()
            )
        },
        groups = { viewModel.drawerTabGroups().map { it.id } },
        paged = { inPages(viewModel.state.value.prefs) },
        text = context::getText,
        edit = { viewModel.editDrawerExtras(it) },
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
        noTabs(prefs).takeUnless { button || privateTab(prefs) }
    }

    // Whether the drawer has a tab bar now, or its row for the index button.
    fun showsBar(prefs: LauncherPrefs): Boolean = DrawerTabsRow.shows(prefs, hasTabs = tabs(prefs) != null)

    private fun tabs(prefs: LauncherPrefs): DrawerTabSet.Tabs? {
        val now = has().let { it.copy(work = it.work && prefs.drawer.drawerWorkTab) }
        return DrawerTabSet.of(prefs, now, inPages(prefs))
    }

    // Whether the bar is in another place on some tabs, as it is set now.
    fun barMoves(prefs: LauncherPrefs): Boolean =
        tabs(prefs)?.let { DrawerDockTabs.moveBar(prefs, DrawerDockTabs.shown(it, groups())) } == true

    // Why Loop drawer pages does nothing: pages that go on to the next tab
    // have no end of their own to loop from. As the drawer decides it
    // (DrawerPageTabs.pagesLoop), from the tabs it would have.
    val noPageLoop: (LauncherPrefs) -> Int? = { prefs ->
        val now = has().let { it.copy(work = it.work && prefs.drawer.drawerWorkTab) }
        val tabs = DrawerTabSet.of(prefs, now, paged = true) != null
        R.string.needs_no_tab_swipe.takeIf { tabs && DrawerPageTabs.on(prefs) }
    }

    // Swipe between tabs is Supernova's Isolate tabs the other way round: it
    // shows and writes the opposite of what is stored, so a setup from before
    // reads as it did. Swiping past the last tab lands on the first (#234).
    // In horizontal pages a sideways swipe turns the page first, and only one
    // past a tab's last page changes tab (Supernova #712): the same row, over
    // a value of its own that is off until turned on.
    fun swiping(): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.drawer_tabs_swipe,
            get = ::swipes,
            set = { on -> if (paged()) swipePages(on) else swipeLists(on) },
            subtitleText = {
                text(if (inPages(it)) R.string.drawer_tabs_swipe_pages_summary else R.string.drawer_tabs_swipe_summary)
            }
        ).describedBy(R.string.drawer_tabs_swipe_summary).resettable(swipeReset()),
        SettingItem.Toggle(
            R.string.drawer_tabs_loop,
            get = { it.drawer.drawerTabsLoop },
            set = { on -> write(PrefWrite(Pref.drawerTabsLoop, on)) },
            subtitle = R.string.drawer_tabs_loop_summary
        ).hiddenWhen { needsOn(R.string.drawer_tabs_swipe, !swipes(it)) }.nested()
    ).map { row ->
        row.hiddenWhen { prefs -> noTabs(prefs).takeUnless { privateTab(prefs) } }
            .waitsOn(R.string.drawer_tab_bar_shown) { !OffSwitch.TAB_BAR.isOn(it) && !privateTab(it) }
    }

    private fun swipes(prefs: LauncherPrefs): Boolean =
        if (inPages(prefs)) DrawerPageTabs.on(prefs) else !prefs.drawer.drawerTabsNoSwipe

    private fun swipeLists(on: Boolean) = write(PrefWrite(Pref.drawerTabsNoSwipe, !on))

    private fun swipePages(on: Boolean) = edit { copy(drawerPagesSwipeTabs = on) }

    // Both values go back, whichever style shows; the default the row names is
    // the one of the style in use. The extras first: RowReset.run goes on to
    // the next row, which may write them too, at the first write it sees.
    private fun swipeReset() = RowReset(
        differs = { a, b -> stored(a) != stored(b) },
        default = { now, fresh -> fresh.withDrawer { copy(drawerStyle = now.drawer.drawerStyle) } }
    ) { target ->
        swipePages(DrawerPageTabs.on(target))
        swipeLists(!target.drawer.drawerTabsNoSwipe)
    }

    private fun stored(prefs: LauncherPrefs) = DrawerPageTabs.on(prefs) to prefs.drawer.drawerTabsNoSwipe

    // Horizontal pages keep the private space's tab, with All beside it, when
    // there is no other and when the bar is off (DrawerTabSet).
    private fun privateTab(prefs: LauncherPrefs) = has().private && inPages(prefs)

    private companion object {
        fun inPages(prefs: LauncherPrefs) = prefs.drawer.drawerStyle == DrawerStyle.PAGED_GRID
    }
}
