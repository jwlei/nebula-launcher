package com.supernova.launcher.ui.settings.groups

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerFolderPlace
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.DrawerTabBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// What a tab's or folder's page, and the list of them, say by the settings
// of the App drawer page.
class GroupWaitsTest {
    private val prefs = LauncherPrefs(
        drawerTabBar = DrawerTabBar.TOP, drawerRememberPosition = false, drawerSort = DrawerSort.ALPHA
    )

    @Test
    fun aTabsSwitchesWaitOnTheTabBar() {
        val off = prefs.copy(drawerTabBar = DrawerTabBar.NONE, drawerRememberPosition = true)

        assertEquals(R.string.needs_drawer_tab_bar, GroupWaits.keep(off, tab = true))
        assertEquals(R.string.needs_drawer_tab_bar, GroupWaits.defaultTab(off))
        assertNull(GroupWaits.keep(off, tab = false))
        assertNull(GroupWaits.keep(prefs, tab = true))
    }

    @Test
    fun theDefaultTabIsNotUsedWhileTheLastOneIsRemembered() {
        assertNull(GroupWaits.defaultTab(prefs))
        assertEquals(
            R.string.needs_tab_not_remembered, GroupWaits.defaultTab(prefs.copy(drawerRememberPosition = true))
        )
    }

    @Test
    fun allIsNoTabToOpenOnWhileItIsHidden() {
        val hiding = prefs.copy(drawerHideAllTab = true)
        assertNull(GroupWaits.defaultAll(prefs, groups = true))
        assertEquals(R.string.needs_all_tab_shown, GroupWaits.defaultAll(hiding, groups = true))
        assertNull(GroupWaits.defaultAll(hiding, groups = false))
        // What a group tab's switch waits on comes first.
        assertEquals(
            R.string.needs_tab_not_remembered,
            GroupWaits.defaultAll(hiding.copy(drawerRememberPosition = true), groups = true)
        )
    }

    @Test
    fun hidingAllWaitsOnTheTabBarAlone() {
        assertNull(GroupWaits.hideAll(prefs.copy(drawerRememberPosition = true)))
        assertEquals(R.string.needs_drawer_tab_bar, GroupWaits.hideAll(prefs.copy(drawerTabBar = DrawerTabBar.NONE)))
    }

    @Test
    fun theFoldersKeepThisOrderUnlessTheyGoByLetter() {
        fun hint(place: DrawerFolderPlace, sort: DrawerSort) =
            GroupListBuilder.folderHint(DrawerFolderPlace.with(prefs, place).copy(drawerSort = sort))

        assertEquals(R.string.group_folder_hint, hint(DrawerFolderPlace.TOP, DrawerSort.ALPHA))
        assertEquals(R.string.group_folder_letter_hint, hint(DrawerFolderPlace.LETTER_FIRST, DrawerSort.ALPHA))
        assertEquals(R.string.group_folder_letter_hint, hint(DrawerFolderPlace.LETTER_SORTED, DrawerSort.ALPHA))
        // No letters to go by: after the apps, in this order.
        assertEquals(R.string.group_folder_hint, hint(DrawerFolderPlace.LETTER_SORTED, DrawerSort.MOST_USED))
        assertEquals(R.string.group_folder_hint, hint(DrawerFolderPlace.LETTER_SORTED, DrawerSort.CUSTOM))
    }
}
