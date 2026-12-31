package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.MenuPrefs
import com.jwlei.nebula.data.withMenu
import com.jwlei.nebula.ui.PopupExtraRow
import com.jwlei.nebula.ui.PopupRows
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// When the long-press menu's shortcut looks have nothing to show on.
class PopupLookWaitsTest {

    private val homeOff = PopupRows.encode(PopupRows.homeDefaults - PopupExtraRow.SHORTCUTS)
    private val drawerOff = PopupRows.encode(PopupRows.drawerDefaults - PopupExtraRow.SHORTCUTS)
    private val bothOff = LauncherPrefs(menu = MenuPrefs(popupItemsHome = homeOff, popupItemsDrawer = drawerOff))

    @Test
    fun bothLooksWorkAsInstalled() {
        assertFalse(PopupLookWaits.noShortcuts(LauncherPrefs()))
        assertFalse(PopupLookWaits.noTiles(LauncherPrefs()))
    }

    @Test
    fun shortcutsInOneOfTheMenusAreEnough() {
        assertFalse(PopupLookWaits.noShortcuts(LauncherPrefs(menu = MenuPrefs(popupItemsHome = homeOff))))
        assertFalse(PopupLookWaits.noShortcuts(LauncherPrefs(menu = MenuPrefs(popupItemsDrawer = drawerOff))))
        assertFalse(
            PopupLookWaits.noTiles(
                LauncherPrefs(menu = MenuPrefs(popupItemsHome = homeOff, popupNotifications = false))
            )
        )
    }

    // The card is for shortcuts alone; the tiles hold notifications too.
    @Test
    fun withShortcutsOffInBothTheTilesStillWorkForNotifications() {
        assertTrue(PopupLookWaits.noShortcuts(bothOff))
        assertFalse(PopupLookWaits.noTiles(bothOff.withMenu { copy(popupNotifications = true) }))
        assertTrue(PopupLookWaits.noTiles(bothOff.withMenu { copy(popupNotifications = false) }))
    }
}
