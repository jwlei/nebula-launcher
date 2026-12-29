package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerMemoryTest {

    @Test
    fun `the scroll is kept as it always was until it is turned off`() {
        assertTrue(DrawerExtras().drawerRememberScroll)
        val memory = DrawerMemory.of(LauncherPrefs(drawer = DrawerPrefs(drawerRememberPosition = true)))
        assertTrue(memory.keepsTab)
        assertTrue(memory.keepsScroll)
    }

    @Test
    fun `a picked tab starts at the top until every tab is opted into`() {
        assertFalse(DrawerExtras().drawerRememberEveryTab)
        assertFalse(DrawerMemory.of(LauncherPrefs(drawer = DrawerPrefs(drawerRememberPosition = true))).keepsEveryTab)
        val extras = DrawerExtras(drawerRememberEveryTab = true).encode()
        assertTrue(
            DrawerMemory.of(
                LauncherPrefs(drawer = DrawerPrefs(drawerRememberPosition = true, drawerExtras = extras))
            ).keepsEveryTab
        )
    }

    @Test
    fun `every tab needs the scroll and the tab kept`() {
        assertFalse(DrawerMemory(tab = true, scroll = false, everyTab = true).keepsEveryTab)
        assertFalse(DrawerMemory(tab = false, scroll = true, everyTab = true).keepsEveryTab)
    }

    @Test
    fun `the tab can be kept without its scroll`() {
        val extras = DrawerExtras(drawerRememberScroll = false).encode()
        val memory = DrawerMemory.of(
            LauncherPrefs(drawer = DrawerPrefs(drawerRememberPosition = true, drawerExtras = extras))
        )
        assertTrue(memory.keepsTab)
        assertFalse(memory.keepsScroll)
    }

    @Test
    fun `without the tab kept no scroll is either`() {
        val memory = DrawerMemory.of(LauncherPrefs(drawer = DrawerPrefs(drawerRememberPosition = false)))
        assertFalse(memory.keepsTab)
        assertFalse(memory.keepsScroll)
    }

    @Test
    fun `each tab keeps its own place, the main list included`() {
        val places = TabPlaces<Int>()
        places.keep(null, 1)
        places.keep("work", 2)
        places.keep(null, 3)
        assertEquals(3, places.of(null))
        assertEquals(2, places.of("work"))
        assertNull(places.of("games"))
        places.clear()
        assertNull(places.of("work"))
    }
}
