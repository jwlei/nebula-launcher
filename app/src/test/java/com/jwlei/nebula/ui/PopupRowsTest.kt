package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withMenu
import com.jwlei.nebula.ui.PopupExtraRow.APP_INFO
import com.jwlei.nebula.ui.PopupExtraRow.CLOSE_APP
import com.jwlei.nebula.ui.PopupExtraRow.DRAWER_GROUPS
import com.jwlei.nebula.ui.PopupExtraRow.DRAWER_LOCK
import com.jwlei.nebula.ui.PopupExtraRow.FAVORITES_ROW
import com.jwlei.nebula.ui.PopupExtraRow.HIDE
import com.jwlei.nebula.ui.PopupExtraRow.LOCK
import com.jwlei.nebula.ui.PopupExtraRow.NOTIFICATIONS
import com.jwlei.nebula.ui.PopupExtraRow.PLAY_STORE
import com.jwlei.nebula.ui.PopupExtraRow.RELAUNCH
import com.jwlei.nebula.ui.PopupExtraRow.REMOVE
import com.jwlei.nebula.ui.PopupExtraRow.RESIZE
import com.jwlei.nebula.ui.PopupExtraRow.SAVE_APK
import com.jwlei.nebula.ui.PopupExtraRow.SHARE
import com.jwlei.nebula.ui.PopupExtraRow.SHORTCUTS
import com.jwlei.nebula.ui.PopupExtraRow.SPLIT_SCREEN
import com.jwlei.nebula.ui.PopupExtraRow.UNINSTALL
import com.jwlei.nebula.ui.PopupExtraRow.WIDGETS
import kotlin.test.Test
import kotlin.test.assertEquals

class PopupRowsTest {

    // Always in a home menu until each became a choice.
    private val wereAlwaysThere = setOf(APP_INFO, REMOVE, RESIZE)

    private fun home(stored: String) = PopupRows.decode(stored, PopupRows.homeDefaults)

    private fun drawer(stored: String) = PopupRows.decode(stored, PopupRows.drawerDefaults)

    @Test
    fun aListSavedBeforeTheseRowsKeepsTheMenuItHad() {
        val shown = setOf(SHORTCUTS, FAVORITES_ROW, NOTIFICATIONS, DRAWER_LOCK, APP_INFO)
        assertEquals(shown + setOf(HIDE, UNINSTALL, LOCK), drawer("HIDE,UNINSTALL"))
        assertEquals(shown + UNINSTALL, drawer("UNINSTALL"))
        assertEquals(shown, drawer("NONE"))
        assertEquals(wereAlwaysThere + setOf(SHORTCUTS, NOTIFICATIONS, UNINSTALL), home("UNINSTALL"))
        assertEquals(wereAlwaysThere + setOf(SHORTCUTS, NOTIFICATIONS), home("NONE"))
    }

    @Test
    fun appInfoRemoveAndResizeCanEachBeOff() {
        wereAlwaysThere.forEach { row ->
            val off = PopupRows.homeDefaults - row
            assertEquals(off, home(PopupRows.encode(off)))
        }
    }

    @Test
    fun widgetsSplitScreenAndShareAreOffUntilTicked() {
        val new = setOf(WIDGETS, SPLIT_SCREEN, SHARE)
        assertEquals(emptySet(), new intersect (PopupRows.homeDefaults + PopupRows.drawerDefaults))
        assertEquals(PopupRows.homeDefaults + new, home(PopupRows.encode(PopupRows.homeDefaults + new)))
    }

    @Test
    fun widgetsResizeAndRemoveAreTheHomeScreensAlone() {
        assertEquals(emptySet(), setOf(WIDGETS, RESIZE, REMOVE) intersect PopupRows.drawerChoices.toSet())
    }

    // 12L (32) is the first that splits the screen for an app that asks.
    @Test
    fun splitScreenIsOfferedFromAndroid12L() {
        assertEquals(emptyList(), PopupRows.offered(listOf(SPLIT_SCREEN), sdk = 31))
        assertEquals(listOf(SPLIT_SCREEN), PopupRows.offered(listOf(SPLIT_SCREEN), sdk = 32))
    }

    @Test
    fun pinToFavoritesRowCanBeOffAndIsTheDrawersAlone() {
        val off = PopupRows.drawerDefaults - FAVORITES_ROW
        assertEquals(off, drawer(PopupRows.encode(off)))
        assertEquals(
            wereAlwaysThere + setOf(PLAY_STORE, SHORTCUTS, NOTIFICATIONS), home("PLAY_STORE")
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
        val both = listOf(
            SPLIT_SCREEN, SHARE, PLAY_STORE, CLOSE_APP, RELAUNCH, SAVE_APK, APP_INFO, UNINSTALL,
            SHORTCUTS, NOTIFICATIONS
        )

        assertEquals(both, PopupRows.homeChoices - setOf(WIDGETS, RESIZE, REMOVE))
        assertEquals(listOf(WIDGETS, RESIZE), PopupRows.homeChoices.take(2))
        assertEquals(listOf(APP_INFO, REMOVE, UNINSTALL), PopupRows.homeChoices.dropLast(2).takeLast(3))
        assertEquals(listOf(FAVORITES_ROW, DRAWER_GROUPS, HIDE, LOCK, DRAWER_LOCK) + both, PopupRows.drawerChoices)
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

        assertEquals(
            wereAlwaysThere + setOf(PLAY_STORE, SHORTCUTS, NOTIFICATIONS), PopupRows.offered(stored, sdk = 34).toSet()
        )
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
