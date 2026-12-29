package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The other tabs' lists going another way than All's.
class DrawerTabOrderTest {

    private val letters = DrawerLetters.with(
        LauncherPrefs(drawer = DrawerPrefs(drawerFastScroller = true, drawerScrollStyle = DrawerScrollStyle.ALPHABET))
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
        assertEquals(DrawerSort.CUSTOM, other.drawer.drawerSort)
        assertFalse(DrawerLetters.headed(other))
        assertFalse(other.drawer.drawerFastScroller)
        assertEquals(0, AlphabetLook.roomDp(other))
    }

    @Test
    fun switchedOffItIsKeptForTheNextTime() {
        val on = DrawerTabOrder.with(letters) { copy(own = true, sort = DrawerSort.MOST_USED) }
        val off = DrawerTabOrder.with(on) { copy(own = false) }
        assertEquals(DrawerSort.ALPHA, DrawerTabOrder.shown(off, "tab").drawer.drawerSort)

        val again = DrawerTabOrder.with(off) { copy(own = true) }
        assertEquals(DrawerSort.MOST_USED, DrawerTabOrder.shown(again, "tab").drawer.drawerSort)
    }

    private fun sorted(prefs: LauncherPrefs, tab: String?, sort: DrawerSort): LauncherPrefs =
        LauncherPreferences.applied(prefs, DrawerTabOrder.sortWrites(prefs, tab, sort))

    @Test
    fun aSortPickedInATabStaysOnItsSide() {
        val on = DrawerTabOrder.with(LauncherPrefs()) { copy(own = true) }

        val inTab = sorted(on, "tab", DrawerSort.CUSTOM)
        assertEquals(DrawerSort.ALPHA, inTab.drawer.drawerSort)
        assertEquals(DrawerSort.CUSTOM, DrawerTabOrder.shown(inTab, "other").drawer.drawerSort)

        val inAll = sorted(on, null, DrawerSort.MOST_USED)
        assertEquals(DrawerSort.MOST_USED, inAll.drawer.drawerSort)
        assertEquals(DrawerSort.ALPHA, DrawerTabOrder.shown(inAll, "tab").drawer.drawerSort)
    }

    @Test
    fun aSortPickedInATabIsEveryTabsWhileItIsOff() {
        val picked = sorted(LauncherPrefs(), "tab", DrawerSort.CUSTOM)
        assertEquals(DrawerSort.CUSTOM, picked.drawer.drawerSort)
        assertEquals(null, DrawerExtras.of(picked).tabOrder)
    }

    private fun LauncherPrefs.order(on: Boolean) = DrawerExtras.with(this, DrawerTabOrder.switchOrder(this, on))
    private fun LauncherPrefs.bar(on: Boolean) = DrawerExtras.with(this, DrawerTabOrder.switchBar(this, on))
    private fun LauncherPrefs.others() = DrawerTabOrder.shown(this, "tab")
    private fun older(json: String) = letters.withDrawer { copy(drawerExtras = """{"tabOrder":$json}""") }

    // One switch was for both: a setup from then goes on as it was.
    @Test
    fun aSetupFromBeforeHasBothOrNeither() {
        val on = older("""{"own":true,"sort":"MOST_USED","scrollbar":false}""")
        assertTrue(DrawerTabOrder.stored(on).own)
        assertTrue(DrawerTabOrder.stored(on).barOwn)
        assertEquals(DrawerSort.MOST_USED, on.others().drawer.drawerSort)
        assertFalse(on.others().drawer.drawerFastScroller)

        val off = older("""{"sort":"MOST_USED","scrollbar":false}""")
        assertFalse(DrawerTabOrder.stored(off).barOwn)
        assertEquals(off, off.others())
        // What it kept is still there, for either switch.
        assertFalse(off.bar(on = true).others().drawer.drawerFastScroller)
        assertEquals(DrawerSort.MOST_USED, off.order(on = true).others().drawer.drawerSort)
    }

    @Test
    fun eitherSwitchLeavesTheOtherAsItIs() {
        val on = older("""{"own":true,"sort":"MOST_USED","scrollbar":false}""")
        val barOnly = on.order(on = false)
        assertEquals(DrawerSort.ALPHA, barOnly.others().drawer.drawerSort)
        assertFalse(barOnly.others().drawer.drawerFastScroller)

        val orderOnly = on.bar(on = false)
        assertEquals(DrawerSort.MOST_USED, orderOnly.others().drawer.drawerSort)
        assertTrue(orderOnly.others().drawer.drawerFastScroller)

        val fresh = letters.order(on = true)
        assertTrue(DrawerTabOrder.stored(fresh).own)
        assertFalse(DrawerTabOrder.stored(fresh).barOwn)
    }

    // The scrollbar changed for All after the order was set apart: switched
    // on later, the other tabs' starts from what they show then.
    @Test
    fun theSecondSwitchMovesNothingEither() {
        val later = letters.order(on = true).withDrawer { copy(drawerScrollStyle = DrawerScrollStyle.SCROLLBAR) }
        val both = later.bar(on = true)
        assertEquals(DrawerScrollStyle.SCROLLBAR, both.others().drawer.drawerScrollStyle)

        val sorted = letters.bar(on = true).withDrawer { copy(drawerSort = DrawerSort.MOST_USED) }
        assertEquals(DrawerSort.MOST_USED, sorted.order(on = true).others().drawer.drawerSort)
    }

    @Test
    fun aScrollbarOfItsOwnIsKeptForTheNextTime() {
        val plain = DrawerTabOrder.with(letters.bar(on = true)) { copy(scrollStyle = DrawerScrollStyle.SCROLLBAR) }
        val again = plain.bar(on = false).bar(on = true)
        assertEquals(DrawerScrollStyle.ALPHABET, plain.bar(on = false).others().drawer.drawerScrollStyle)
        assertEquals(DrawerScrollStyle.SCROLLBAR, again.others().drawer.drawerScrollStyle)
    }

    // With only the scrollbar apart, a sort picked in a tab is every tab's.
    @Test
    fun aSortGoesByTheOrdersSwitchAlone() {
        val picked = sorted(letters.bar(on = true), "tab", DrawerSort.INSTALL_DATE)
        assertEquals(DrawerSort.INSTALL_DATE, picked.drawer.drawerSort)
        assertEquals(DrawerSort.INSTALL_DATE, picked.others().drawer.drawerSort)
    }
}
