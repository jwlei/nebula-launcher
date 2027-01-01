package com.jwlei.nebula.ui.settings.groups

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerFolderPlace
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.DrawerTabBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// What a tab's or folder's page, and the list of them, say by the settings
// of the App drawer page.
class GroupWaitsTest {
    private val prefs = LauncherPrefs(
        drawer = DrawerPrefs(
            drawerTabBar = DrawerTabBar.TOP,
            drawerRememberPosition = false,
            drawerSort = DrawerSort.ALPHA
        )
    )

    @Test
    fun aTabsSwitchesWaitOnTheTabBar() {
        val off = prefs.withDrawer { copy(drawerTabBar = DrawerTabBar.NONE, drawerRememberPosition = true) }

        assertEquals(R.string.needs_tab_bar_on, GroupWaits.hideInAll(off, tab = true))
        assertEquals(R.string.needs_tab_bar_on, GroupWaits.defaultTab(off))
        assertNull(GroupWaits.hideInAll(off, tab = false))
        assertEquals(R.string.group_hidden_by_tab, GroupWaits.hideInAll(prefs, tab = false, byItsTab = true))
        assertNull(GroupWaits.hideInAll(prefs, tab = true))
    }

    @Test
    fun theDefaultTabIsNotUsedWhileTheLastOneIsRemembered() {
        assertNull(GroupWaits.defaultTab(prefs))
        assertEquals(
            R.string.needs_no_remembered_tab, GroupWaits.defaultTab(prefs.withDrawer {
                copy(drawerRememberPosition = true)
            })
        )
    }

    @Test
    fun allIsNoTabToOpenOnWhileItIsHidden() {
        val hiding = prefs.withDrawer { copy(drawerHideAllTab = true) }
        assertNull(GroupWaits.defaultAll(prefs, groups = true))
        assertEquals(R.string.needs_all_tab_shown, GroupWaits.defaultAll(hiding, groups = true))
        assertNull(GroupWaits.defaultAll(hiding, groups = false))
        // What a group tab's switch waits on comes first.
        assertEquals(
            R.string.needs_no_remembered_tab,
            GroupWaits.defaultAll(hiding.withDrawer { copy(drawerRememberPosition = true) }, groups = true)
        )
    }

    @Test
    fun hidingAllWaitsOnTheTabBarAlone() {
        assertNull(GroupWaits.hideAll(prefs.withDrawer { copy(drawerRememberPosition = true) }))
        assertEquals(R.string.needs_tab_bar_on, GroupWaits.hideAll(prefs.withDrawer {
            copy(drawerTabBar = DrawerTabBar.NONE)
        }))
    }

    @Test
    fun theFoldersKeepThisOrderUnlessTheyGoByLetter() {
        fun hint(place: DrawerFolderPlace, sort: DrawerSort) =
            GroupListBuilder.folderHint(DrawerFolderPlace.with(prefs, place).withDrawer { copy(drawerSort = sort) })

        assertEquals(R.string.group_folder_hint, hint(DrawerFolderPlace.TOP, DrawerSort.ALPHA))
        assertEquals(R.string.group_folder_letter_hint, hint(DrawerFolderPlace.LETTER_FIRST, DrawerSort.ALPHA))
        assertEquals(R.string.group_folder_letter_hint, hint(DrawerFolderPlace.LETTER_SORTED, DrawerSort.ALPHA))
        // No letters to go by: after the apps, in this order.
        assertEquals(R.string.group_folder_hint, hint(DrawerFolderPlace.LETTER_SORTED, DrawerSort.MOST_USED))
        assertEquals(R.string.group_folder_hint, hint(DrawerFolderPlace.LETTER_SORTED, DrawerSort.CUSTOM))
    }
}
