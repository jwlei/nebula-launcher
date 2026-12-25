package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.PopupExtraRow
import com.supernova.launcher.ui.PopupRows
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// When the long-press menu's shortcut looks have nothing to show on.
class PopupLookWaitsTest {

    private val homeOff = PopupRows.encode(PopupRows.homeDefaults - PopupExtraRow.SHORTCUTS)
    private val drawerOff = PopupRows.encode(PopupRows.drawerDefaults - PopupExtraRow.SHORTCUTS)
    private val bothOff = LauncherPrefs(popupItemsHome = homeOff, popupItemsDrawer = drawerOff)

    @Test
    fun bothLooksWorkAsInstalled() {
        assertFalse(PopupLookWaits.noShortcuts(LauncherPrefs()))
        assertFalse(PopupLookWaits.noTiles(LauncherPrefs()))
    }

    @Test
    fun shortcutsInOneOfTheMenusAreEnough() {
        assertFalse(PopupLookWaits.noShortcuts(LauncherPrefs(popupItemsHome = homeOff)))
        assertFalse(PopupLookWaits.noShortcuts(LauncherPrefs(popupItemsDrawer = drawerOff)))
        assertFalse(PopupLookWaits.noTiles(LauncherPrefs(popupItemsHome = homeOff, popupNotifications = false)))
    }

    // The card is for shortcuts alone; the tiles hold notifications too.
    @Test
    fun withShortcutsOffInBothTheTilesStillWorkForNotifications() {
        assertTrue(PopupLookWaits.noShortcuts(bothOff))
        assertFalse(PopupLookWaits.noTiles(bothOff.copy(popupNotifications = true)))
        assertTrue(PopupLookWaits.noTiles(bothOff.copy(popupNotifications = false)))
    }
}
