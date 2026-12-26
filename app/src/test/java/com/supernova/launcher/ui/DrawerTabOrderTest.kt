package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The other tabs' lists going another way than All's.
class DrawerTabOrderTest {

    private val letters = DrawerLetters.with(
        LauncherPrefs(drawerFastScroller = true, drawerScrollStyle = DrawerScrollStyle.ALPHABET)
    ) { copy(grouped = true) }

    @Test
    fun everyTabGoesAsAllUntilItIsOn() {
        assertEquals(letters, DrawerTabOrder.shown(letters, null))
        assertEquals(letters, DrawerTabOrder.shown(letters, "tab"))
    }

    @Test
    fun switchedOnItMovesNothing() {
        val on = DrawerTabOrder.with(letters) { copy(own = true) }
        assertEquals(on, DrawerTabOrder.shown(on, "tab"))
    }

    // Letters and their column on All, neither on the other tabs.
    @Test
    fun allKeepsItsLettersWhileOtherTabsHaveNone() {
        val prefs = DrawerTabOrder.with(letters) {
            copy(own = true, sort = DrawerSort.CUSTOM, grouped = false, scrollbar = false)
        }
        val all = DrawerTabOrder.shown(prefs, null)
        val other = DrawerTabOrder.shown(prefs, "tab")

        assertTrue(DrawerLetters.headed(all))
        assertTrue(AlphabetLook.roomDp(all) > 0)
        assertEquals(DrawerSort.CUSTOM, other.drawerSort)
        assertFalse(DrawerLetters.headed(other))
        assertFalse(other.drawerFastScroller)
        assertEquals(0, AlphabetLook.roomDp(other))
    }

    @Test
    fun switchedOffItIsKeptForTheNextTime() {
        val on = DrawerTabOrder.with(letters) { copy(own = true, sort = DrawerSort.MOST_USED) }
        val off = DrawerTabOrder.with(on) { copy(own = false) }
        assertEquals(DrawerSort.ALPHA, DrawerTabOrder.shown(off, "tab").drawerSort)

        val again = DrawerTabOrder.with(off) { copy(own = true) }
        assertEquals(DrawerSort.MOST_USED, DrawerTabOrder.shown(again, "tab").drawerSort)
    }

    private fun sorted(prefs: LauncherPrefs, tab: String?, sort: DrawerSort): LauncherPrefs =
        LauncherPreferences.applied(prefs, DrawerTabOrder.sortWrites(prefs, tab, sort))

    @Test
    fun aSortPickedInATabStaysOnItsSide() {
        val on = DrawerTabOrder.with(LauncherPrefs()) { copy(own = true) }

        val inTab = sorted(on, "tab", DrawerSort.CUSTOM)
        assertEquals(DrawerSort.ALPHA, inTab.drawerSort)
        assertEquals(DrawerSort.CUSTOM, DrawerTabOrder.shown(inTab, "other").drawerSort)

        val inAll = sorted(on, null, DrawerSort.MOST_USED)
        assertEquals(DrawerSort.MOST_USED, inAll.drawerSort)
        assertEquals(DrawerSort.ALPHA, DrawerTabOrder.shown(inAll, "tab").drawerSort)
    }

    @Test
    fun aSortPickedInATabIsEveryTabsWhileItIsOff() {
        val picked = sorted(LauncherPrefs(), "tab", DrawerSort.CUSTOM)
        assertEquals(DrawerSort.CUSTOM, picked.drawerSort)
        assertEquals(null, DrawerExtras.of(picked).tabOrder)
    }
}
