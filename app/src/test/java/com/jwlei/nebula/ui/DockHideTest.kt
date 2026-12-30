package com.jwlei.nebula.ui

import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.gesture.GestureAction
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DockHideTest {

    @After
    fun shown() = DockHide.setByHand()

    @Test
    fun `the action hides the dock and shows it again`() {
        DockHide.toggle()
        assertTrue(DockHide.hidden)
        DockHide.toggle()
        assertFalse(DockHide.hidden)
    }

    @Test
    fun `Show dock in Settings brings a hidden dock back`() {
        DockHide.toggle()
        DockHide.setByHand()
        assertFalse(DockHide.hidden)
    }

    @Test
    fun `only what is in the dock goes with it`() {
        val folder = LauncherItem("folder", ItemType.FOLDER, ContainerType.DOCK)
        val inFolder = LauncherItem("inside", ItemType.APP, ContainerType.FOLDER, folderId = "folder")
        val docked = LauncherItem("docked", ItemType.APP, ContainerType.DOCK)
        val onPage = LauncherItem("page", ItemType.APP)
        val items = listOf(folder, inFolder, docked, onPage)

        assertTrue(DockHide.hidesItself(docked, items))
        assertTrue(DockHide.hidesItself(folder, items))
        assertTrue(DockHide.hidesItself(inFolder, items))
        assertFalse(DockHide.hidesItself(onPage, items))
    }

    // Side by side in the action picker, and once taken for one another.
    @Test
    fun `hiding and expanding the dock have an icon each`() =
        assertNotEquals(ActionIcons.of(GestureAction.TOGGLE_DOCK), ActionIcons.of(GestureAction.EXPAND_DOCK))
}
