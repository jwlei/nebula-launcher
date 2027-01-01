package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The order picked with the drawer's Sort button, for as long as it is open.
class PassingSortTest {

    private val together = LauncherPrefs()
    private val apart = DrawerTabOrder.with(together) { copy(own = true, sort = DrawerSort.INSTALL_DATE) }

    private fun PassingSort.of(prefs: LauncherPrefs, tab: String?) = over(prefs, tab).drawer.drawerSort

    @Test
    fun aPickLeavesTheSettingAsItIs() {
        val passing = PassingSort().apply { pick(together, null, DrawerSort.MOST_USED) }

        assertEquals(DrawerSort.MOST_USED, passing.of(together, null))
        assertEquals(DrawerSort.ALPHA, together.drawer.drawerSort)
    }

    @Test
    fun forgottenTheListGoesByTheSettingAgain() {
        val passing = PassingSort().apply { pick(together, null, DrawerSort.MOST_USED) }

        assertTrue(passing.clear())
        assertEquals(DrawerSort.ALPHA, passing.of(together, null))
        assertFalse(passing.clear())
    }

    @Test
    fun aPickIsEveryTabsWhileTheyShareOneOrder() {
        val passing = PassingSort().apply { pick(together, "tab", DrawerSort.MOST_USED) }

        assertEquals(DrawerSort.MOST_USED, passing.of(together, null))
        assertEquals(DrawerSort.MOST_USED, passing.of(together, "other"))
    }

    @Test
    fun aPickStaysOnItsSideWhereTheOrdersAreApart() {
        val inTab = PassingSort().apply { pick(apart, "tab", DrawerSort.MOST_USED) }
        assertEquals(DrawerSort.ALPHA, inTab.of(apart, null))
        assertEquals(DrawerSort.MOST_USED, inTab.of(apart, "other"))

        val inAll = PassingSort().apply { pick(apart, null, DrawerSort.MOST_USED) }
        assertEquals(DrawerSort.MOST_USED, inAll.of(apart, null))
        assertEquals(DrawerSort.INSTALL_DATE, inAll.of(apart, "tab"))
    }
}
