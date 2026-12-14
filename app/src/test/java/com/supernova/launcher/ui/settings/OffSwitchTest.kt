package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerTabBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OffSwitchTest {

    private val bar = OffSwitch.TAB_BAR

    @Test
    fun hiddenReadsAsOff() {
        assertFalse(bar.isOn(LauncherPrefs(drawerTabBar = DrawerTabBar.NONE)))
        assertTrue(bar.isOn(LauncherPrefs(drawerTabBar = DrawerTabBar.BOTTOM)))
    }

    @Test
    fun onPutsItBackWhereItStood() {
        assertEquals(DrawerTabBar.BOTTOM, bar.comeBack("BOTTOM"))
    }

    @Test
    fun withNothingUsableRememberedItIsTheDefault() {
        assertEquals(DrawerTabBar.TOP, bar.comeBack(null))
        assertEquals(DrawerTabBar.TOP, bar.comeBack("SIDEWAYS"))
        // Never back to off: the switch would seem stuck.
        assertEquals(DrawerTabBar.TOP, bar.comeBack("NONE"))
    }
}
