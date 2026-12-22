package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PrivateSpace

// Nebula: which tabs the drawer's bar holds, in the order it shows them
// (All, the group tabs, Work, Private), and a group tab's icon. Shared by
// the drawer (DrawerController.rebuildTabs) and the App drawer's settings
// preview, so the preview's bar is the one the drawer will have.
object DrawerTabSet {

    // What there is to put on tabs: group tabs, the work profile's apps
    // (with its tab on) and a private space that shows.
    data class Has(val groups: Boolean, val work: Boolean, val private: Boolean)

    class Tabs(val all: Boolean, val work: Boolean, val groups: Boolean, val private: Boolean)

    // The private space shows unless the system hides it while locked.
    fun shows(space: PrivateSpace?): Boolean = space != null && !(space.locked && space.hiddenWhenLocked)

    // With no other tabs to show (the bar off, or no group or work tabs),
    // the private space is a section at the end of the list rather than a
    // tab of its own. The paged style cuts its pages from a flat list with
    // no room for a header, so it keeps the tab.
    fun privateSection(prefs: LauncherPrefs, has: Has, paged: Boolean): Boolean {
        val noOtherTabs = prefs.drawerTabBar == DrawerTabBar.NONE || (!has.groups && !has.work)
        return noOtherTabs && !paged && has.private
    }

    // Null for no bar: it is off (Hidden), or there is nothing to tab and
    // no private tab to keep it up. Off, the group and work tabs go and
    // All stays, whatever hides it.
    fun of(prefs: LauncherPrefs, has: Has, paged: Boolean): Tabs? {
        val private = has.private && !privateSection(prefs, has, paged)
        val off = prefs.drawerTabBar == DrawerTabBar.NONE
        val nothingToTab = off || (!has.groups && !has.work)
        if (nothingToTab && !private) return null
        return Tabs(all = !hidesAll(prefs, has.groups), work = has.work && !off, groups = !off, private = private)
    }

    // Hide the All tab counts only while the bar has a group tab to show instead.
    private fun hidesAll(prefs: LauncherPrefs, groups: Boolean): Boolean =
        prefs.drawerHideAllTab && groups && prefs.drawerTabBar != DrawerTabBar.NONE

    // Default tab's value with no group picked, where there are group tabs to
    // pick from: the drawer opens on the bar's first tab, which is All unless
    // that one is hidden.
    @StringRes
    fun startLabel(prefs: LauncherPrefs): Int =
        if (hidesAll(prefs, groups = true)) R.string.drawer_first_tab else R.string.drawer_all

    // A group tab's icon: the picture picked for it (custom), drawn as it
    // is, else the glyph its name calls for.
    fun groupIcon(context: Context, group: DrawerGroup, custom: Drawable?): Drawable =
        custom?.let { TabIcons.Untinted(it) } ?: TabIcons.groupGlyph(context, group.name)
}
