package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.PopupExtraRow.HIDE
import com.supernova.launcher.ui.PopupExtraRow.LOCK
import com.supernova.launcher.ui.PopupExtraRow.PLAY_STORE
import com.supernova.launcher.ui.PopupExtraRow.SHORTCUTS
import com.supernova.launcher.ui.PopupExtraRow.UNINSTALL
import kotlin.test.Test
import kotlin.test.assertEquals

class PopupRowsTest {

    private fun drawer(stored: String) = PopupRows.decode(stored, PopupRows.drawerDefaults)

    @Test
    fun aListSavedBeforeTheseRowsKeepsTheMenuItHad() {
        assertEquals(setOf(HIDE, UNINSTALL, LOCK, SHORTCUTS), drawer("HIDE,UNINSTALL"))
        assertEquals(setOf(UNINSTALL, SHORTCUTS), drawer("UNINSTALL"))
        assertEquals(setOf(SHORTCUTS), drawer("NONE"))
    }

    @Test
    fun makePrivateAndHideAreSetApart() {
        listOf(setOf(HIDE), setOf(LOCK), setOf(HIDE, LOCK)).forEach { rows ->
            assertEquals(rows, drawer(PopupRows.encode(rows)))
        }
    }

    @Test
    fun shortcutsCanBeOffAloneOrWithEverything() {
        listOf(emptySet(), setOf(PLAY_STORE), setOf(PLAY_STORE, SHORTCUTS)).forEach { rows ->
            assertEquals(rows, PopupRows.decode(PopupRows.encode(rows), PopupRows.homeDefaults))
        }
    }

    @Test
    fun theMenusDifferByTheirRowsNotByHowTheyAreStored() {
        val fresh = LauncherPrefs()
        val sameByHand = fresh.copy(popupItemsHome = PopupRows.encode(PopupRows.homeDefaults))

        assertEquals(false, PopupRows.differ(sameByHand, fresh))
        assertEquals(true, PopupRows.differ(fresh.copy(popupItemsHome = PopupRows.encode(emptySet())), fresh))
        assertEquals(true, PopupRows.differ(fresh.copy(popupItemsDrawer = "UNINSTALL"), fresh))
    }
}
