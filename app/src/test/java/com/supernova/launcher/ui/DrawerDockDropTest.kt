package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.GroupPick
import com.supernova.launcher.data.LaunchableApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// What a drawer dock icon dropped on a group's tab puts in the group.
class DrawerDockDropTest {

    private val maps = LaunchableApp("com.maps", "com.maps.Main", "Maps")
    private val games = DrawerGroup("Games", emptySet(), type = DrawerGroupType.FOLDER, id = "g1")

    private fun pickOf(key: String): GroupPick? = DrawerDockDrop.pickOf(
        key,
        app = { appKey -> maps.takeIf { appKey == "0/com.maps/com.maps.Main" } },
        folder = { id -> games.takeIf { it.id == id } }
    )

    @Test
    fun anAppGoesIn() {
        val key = DrawerDock.appKey(maps.userSerial, maps.packageName, maps.className)
        assertEquals(GroupPick.App(maps), pickOf(key))
    }

    // It left the dock and went nowhere: only apps were looked up.
    @Test
    fun aFolderGoesInToo() {
        assertEquals(GroupPick.Folder(games), pickOf(DrawerDock.folderKey("g1")))
    }

    @Test
    fun whatIsGoneOrIsNeitherGoesNowhere() {
        assertNull(pickOf(DrawerDock.folderKey("deleted")))
        assertNull(pickOf(DrawerDock.appKey(0L, "com.gone", "com.gone.Main")))
        assertNull(pickOf(DrawerDock.widgetKey(7)))
    }
}
