package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PrivateSpace
import com.supernova.launcher.ui.settings.groups.GroupWaits

// Nebula: which tabs the drawer's bar holds (DrawerTabSlot has their order),
// the one it opens on, All's name and a group tab's icon. Shared by the
// drawer (DrawerController.rebuildTabs) and the App drawer's settings
// preview, so the preview's bar is the one the drawer will have.
object DrawerTabSet {

    // What there is to put on tabs: group tabs, the work profile's apps
    // (with its tab on), a private space that shows, and new apps (NewApps).
    data class Has(val groups: Boolean, val work: Boolean, val private: Boolean, val new: Boolean = false) {
        // Whether anything but Private stands beside All.
        val others: Boolean get() = groups || work || new
    }

    class Tabs(
        val all: Boolean,
        val work: Boolean,
        val groups: Boolean,
        val private: Boolean,
        val new: Boolean = false
    )

    // The private space shows unless the system hides it while locked.
    fun shows(space: PrivateSpace?): Boolean = space != null && !(space.locked && space.hiddenWhenLocked)

    // With no other tabs to show (the bar off, or no group or work tabs),
    // the private space is a section at the end of the list rather than a
    // tab of its own. The paged style cuts its pages from a flat list with
    // no room for a header, so it keeps the tab.
    fun privateSection(prefs: LauncherPrefs, has: Has, paged: Boolean): Boolean {
        val noOtherTabs = prefs.drawerTabBar == DrawerTabBar.NONE || !has.others
        return noOtherTabs && !paged && has.private
    }

    // Null for no bar: it is off (Hidden), or there is nothing to tab and
    // no private tab to keep it up. Off, the group and work tabs go and
    // All stays, whatever hides it.
    fun of(prefs: LauncherPrefs, has: Has, paged: Boolean): Tabs? {
        val private = has.private && !privateSection(prefs, has, paged)
        val off = prefs.drawerTabBar == DrawerTabBar.NONE
        val nothingToTab = off || !has.others
        if (nothingToTab && !private) return null
        return Tabs(
            all = !hidesAll(prefs, has.groups), work = has.work && !off, groups = !off, private = private,
            new = has.new && !off
        )
    }

    // Hide the All tab counts only while the bar has a group tab to show instead.
    fun hidesAll(prefs: LauncherPrefs, groups: Boolean): Boolean =
        prefs.drawerHideAllTab && groups && prefs.drawerTabBar != DrawerTabBar.NONE

    // The place in the bar of the tab the drawer opens on: the one picked
    // (Pref.drawerDefaultTab: the group's id, or its name for one from before
    // ids), else All wherever it stands, else, with All hidden, the first.
    fun <T> opensOn(slots: List<DrawerTabSlot<T>>, picked: String, idOf: (T) -> String): Int {
        val group = slots.indexOfFirst { it is DrawerTabSlot.Group && idOf(it.group) == picked }
        return if (group >= 0) group else slots.indexOf(DrawerTabSlot.All).coerceAtLeast(0)
    }

    // Whether a tab's menu has Set as default tab. tab is a group tab's id,
    // null for All; tabs are the ids of the group tabs there are. Not for the
    // default tab itself, which is All while none of those is picked, nor
    // while the Default tab setting has no say (GroupWaits).
    fun offersDefault(prefs: LauncherPrefs, tab: String?, tabs: List<String>): Boolean =
        GroupWaits.defaultTab(prefs) == null && prefs.drawerDefaultTab.takeIf { it in tabs } != tab

    // All's name: the user's own, else the phone language's.
    fun allName(context: Context, prefs: LauncherPrefs): String = allName(prefs, context::getString)

    fun allName(prefs: LauncherPrefs, text: (Int) -> String): String =
        DrawerExtras.of(prefs).allTab.name.ifEmpty { text(R.string.drawer_all) }

    // Default tab's value with no group picked, where there are group tabs to
    // pick from (opensOn): All, or the first tab while All is hidden.
    fun startLabel(prefs: LauncherPrefs, text: (Int) -> String): String =
        if (hidesAll(prefs, groups = true)) text(R.string.drawer_first_tab) else allName(prefs, text)

    // A group tab's icon: the picture picked for it (custom), drawn as it
    // is, else the glyph its name calls for.
    fun groupIcon(context: Context, group: DrawerGroup, custom: Drawable?): Drawable =
        custom?.let { TabIcons.Untinted(it) } ?: TabIcons.groupGlyph(context, group.name)
}
