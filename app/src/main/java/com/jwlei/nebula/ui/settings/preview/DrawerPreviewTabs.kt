package com.jwlei.nebula.ui.settings.preview

import com.google.android.material.tabs.TabLayout
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.NewApps
import com.jwlei.nebula.ui.DrawerDockTabs
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.DrawerTabSet
import com.jwlei.nebula.ui.DrawerTabSlot
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.newApps

// Nebula: the App drawer preview's tabs: those the drawer will have, and the
// one it shows, which is the one the drawer opens on until another is tapped
// (ScreenSample).
internal class DrawerPreviewTabs {

    private class Pick(val key: String?)

    private var picked: Pick? = null

    fun pick(key: String?) {
        picked = Pick(key)
    }

    // In the bar's order; none while there is no bar.
    fun slots(prefs: LauncherPrefs, viewModel: LauncherViewModel): List<DrawerTabSlot<DrawerGroup>> {
        val groups = viewModel.drawerTabGroups()
        val has = DrawerTabSet.Has(
            groups.isNotEmpty(), viewModel.workTabActive(), DrawerTabSet.shows(viewModel.privateSpace()),
            new = viewModel.newApps().isNotEmpty()
        )
        val set = DrawerTabSet.of(prefs, has, prefs.drawer.drawerStyle == DrawerStyle.PAGED_GRID)
            ?: return emptyList()
        val shown = if (set.groups) groups else emptyList()
        val allAt = DrawerExtras.of(prefs).allTab.placeAmong(shown.map { it.id })
        return DrawerTabSlot.order(set.all, shown, set.work, set.private, allAt) +
            listOfNotNull(DrawerTabSlot.New.takeIf { set.new })
    }

    // The place of the one shown: a tab tapped may be gone since.
    fun shownAt(slots: List<DrawerTabSlot<DrawerGroup>>, opensOn: String): Int {
        val tapped = picked?.let { pick -> slots.indexOfFirst { keyOf(it) == pick.key } } ?: -1
        return if (tapped >= 0) tapped else DrawerTabSet.opensOn(slots, opensOn) { it.id }
    }

    companion object {
        // What its dock and its list go by (DrawerDockTabs); null for All.
        fun keyOf(slot: DrawerTabSlot<DrawerGroup>?): String? = when (slot) {
            null, DrawerTabSlot.All -> null
            is DrawerTabSlot.Group -> slot.group.id
            DrawerTabSlot.Work -> DrawerDockTabs.WORK
            DrawerTabSlot.Private -> DrawerDockTabs.PRIVATE
            DrawerTabSlot.New -> NewApps.NEW_TAB
        }
    }
}

// A tab picked from here on, by its place.
internal fun TabLayout.onPicked(pick: (Int) -> Unit) =
    addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
        override fun onTabSelected(tab: TabLayout.Tab) = pick(tab.position)
        override fun onTabUnselected(tab: TabLayout.Tab) = Unit
        override fun onTabReselected(tab: TabLayout.Tab) = Unit
    })
