package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerDock
import org.junit.Assert.assertEquals
import org.junit.Test

class DockPlateTest {

    // A border goes round the dock without its background too.
    @Test
    fun theDrawerDocksRadiusIsItsOwnUnlessItIsAPill() {
        assertEquals("rounded", 14, DockPlate.drawerRadiusDp(DrawerDock(pill = false, radiusDp = 14)))
        assertEquals("pill", 999, DockPlate.drawerRadiusDp(DrawerDock(pill = true, radiusDp = 14)))
        assertEquals("no background", 14, DockPlate.drawerRadiusDp(DrawerDock(background = false, radiusDp = 14)))
    }
}
