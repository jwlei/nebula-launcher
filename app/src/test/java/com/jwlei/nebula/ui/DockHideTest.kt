package com.jwlei.nebula.ui

import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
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

    private val toggle = ActionShortcut.encode(GestureAction.TOGGLE_DOCK)
    private val docked = LauncherItem("docked", ItemType.APP, ContainerType.DOCK, swipeActionDown = toggle)

    @Test
    fun `the dock icon that hides the dock is no way back`() =
        assertFalse(DockHide.hasWayBack(LauncherPrefs(), listOf(docked)))

    @Test
    fun `a home screen gesture or the Home button is a way back`() {
        val prefs = LauncherPrefs()
        val gesture = setOf(GestureDefaults.encode(Gesture.DOUBLE_TAP, GestureBinding(GestureAction.TOGGLE_DOCK)))
        val byGesture = prefs.copy(gestures = prefs.gestures.copy(gestureBindings = gesture))
        val byHome = prefs.copy(
            gestures = prefs.gestures.copy(homeButtonAction = GestureAction.TOGGLE_DOCK.name)
        )
        assertTrue(DockHide.hasWayBack(byGesture, listOf(docked)))
        assertTrue(DockHide.hasWayBack(byHome, listOf(docked)))
    }

    @Test
    fun `an icon outside the dock is a way back, by a swipe or a tap`() {
        val swiped = LauncherItem("swiped", ItemType.APP, swipeAction = toggle)
        val tapped = LauncherItem("tapped", ItemType.SHORTCUT, intentUri = toggle)
        assertTrue(DockHide.hasWayBack(LauncherPrefs(), listOf(docked, swiped)))
        assertTrue(DockHide.hasWayBack(LauncherPrefs(), listOf(docked, tapped)))
        // Swiped up, this folder opens: the action it holds is not in use.
        val folder = LauncherItem("folder", ItemType.FOLDER, swipeAction = toggle, swipeToOpen = true)
        assertFalse(DockHide.hasWayBack(LauncherPrefs(), listOf(docked, folder)))
    }

    // Side by side in the action picker, and once taken for one another.
    @Test
    fun `hiding and expanding the dock have an icon each`() =
        assertNotEquals(ActionIcons.of(GestureAction.TOGGLE_DOCK), ActionIcons.of(GestureAction.EXPAND_DOCK))
}
