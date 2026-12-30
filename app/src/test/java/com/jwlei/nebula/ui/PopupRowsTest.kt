package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withMenu
import com.jwlei.nebula.ui.PopupExtraRow.CLOSE_APP
import com.jwlei.nebula.ui.PopupExtraRow.DRAWER_GROUPS
import com.jwlei.nebula.ui.PopupExtraRow.DRAWER_LOCK
import com.jwlei.nebula.ui.PopupExtraRow.FAVORITES_ROW
import com.jwlei.nebula.ui.PopupExtraRow.HIDE
import com.jwlei.nebula.ui.PopupExtraRow.LOCK
import com.jwlei.nebula.ui.PopupExtraRow.NOTIFICATIONS
import com.jwlei.nebula.ui.PopupExtraRow.PLAY_STORE
import com.jwlei.nebula.ui.PopupExtraRow.RELAUNCH
import com.jwlei.nebula.ui.PopupExtraRow.SAVE_APK
import com.jwlei.nebula.ui.PopupExtraRow.SHORTCUTS
import com.jwlei.nebula.ui.PopupExtraRow.UNINSTALL
import kotlin.test.Test
import kotlin.test.assertEquals

class PopupRowsTest {

    private fun drawer(stored: String) = PopupRows.decode(stored, PopupRows.drawerDefaults)

    @Test
    fun aListSavedBeforeTheseRowsKeepsTheMenuItHad() {
        val shown = setOf(SHORTCUTS, FAVORITES_ROW, NOTIFICATIONS, DRAWER_LOCK)
        assertEquals(shown + setOf(HIDE, UNINSTALL, LOCK), drawer("HIDE,UNINSTALL"))
        assertEquals(shown + UNINSTALL, drawer("UNINSTALL"))
        assertEquals(shown, drawer("NONE"))
    }

    @Test
    fun pinToFavoritesRowCanBeOffAndIsTheDrawersAlone() {
        val off = PopupRows.drawerDefaults - FAVORITES_ROW
        assertEquals(off, drawer(PopupRows.encode(off)))
        assertEquals(
            setOf(PLAY_STORE, SHORTCUTS, NOTIFICATIONS), PopupRows.decode("PLAY_STORE", PopupRows.homeDefaults)
        )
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

    // As the menu itself has them: Pin to favorites over Add to, Uninstall
    // last of the actions, the app's shortcuts at the end.
    @Test
    fun theRowsAreListedInTheMenusOrder() {
        val home = listOf(PLAY_STORE, CLOSE_APP, RELAUNCH, SAVE_APK, UNINSTALL, SHORTCUTS, NOTIFICATIONS)

        assertEquals(home, PopupRows.homeChoices)
        assertEquals(listOf(FAVORITES_ROW, DRAWER_GROUPS, HIDE, LOCK, DRAWER_LOCK) + home, PopupRows.drawerChoices)
    }

    // Android 14 (34) ended a launcher's say over other apps' processes.
    @Test
    fun closeAppAndRelaunchAreOfferedOnlyBelowAndroid14() {
        listOf(PopupRows.homeChoices, PopupRows.drawerChoices).forEach { choices ->
            assertEquals(choices, PopupRows.offered(choices, sdk = 33))
            assertEquals(choices - setOf(CLOSE_APP, RELAUNCH), PopupRows.offered(choices, sdk = 34))
            assertEquals(choices - setOf(CLOSE_APP, RELAUNCH), PopupRows.offered(choices, sdk = 36))
        }
    }

    // Not shown there, but still in the stored list, for a phone that can.
    @Test
    fun aStoredListKeepsTheRowsThisAndroidCannotOffer() {
        val stored = PopupRows.decode("PLAY_STORE,CLOSE_APP,RELAUNCH", PopupRows.homeDefaults)

        assertEquals(setOf(PLAY_STORE, SHORTCUTS, NOTIFICATIONS), PopupRows.offered(stored, sdk = 34).toSet())
        assertEquals(stored, PopupRows.decode(PopupRows.encode(stored), PopupRows.homeDefaults))
    }

    // Android 14 has neither Close app nor Relaunch, on by hand or not.
    @Test
    fun theCountIsOfTheRowsTheMenuCanHave() {
        val all = LauncherPrefs().withMenu { copy(popupItemsHome = PopupRows.encode(PopupRows.homeChoices.toSet())) }

        assertEquals(PopupRows.homeChoices.size, PopupRows.homeCount(all, sdk = 33))
        assertEquals(PopupRows.homeChoices.size - 2, PopupRows.homeCount(all, sdk = 34))
        assertEquals(PopupRows.drawerDefaults.size, PopupRows.drawerCount(LauncherPrefs(), sdk = 34))
    }
}
