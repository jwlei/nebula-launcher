package com.supernova.launcher.data

import com.supernova.launcher.gesture.ActionShortcut
import com.supernova.launcher.gesture.GestureAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IconGestureTest {
    private val all = IconGesture.entries.toSet()

    @Test
    fun theFingersMainDirectionIsTheSwipe() {
        assertEquals(IconGesture.UP, IconGesture.swipeOf(dx = 10f, dy = -40f, min = 30f, bound = all))
        assertEquals(IconGesture.DOWN, IconGesture.swipeOf(dx = -10f, dy = 40f, min = 30f, bound = all))
        assertEquals(IconGesture.LEFT, IconGesture.swipeOf(dx = -40f, dy = 10f, min = 30f, bound = all))
        assertEquals(IconGesture.RIGHT, IconGesture.swipeOf(dx = 40f, dy = -10f, min = 30f, bound = all))
    }

    @Test
    fun aShortMoveIsNoSwipeYet() {
        assertNull(IconGesture.swipeOf(dx = 20f, dy = 0f, min = 30f, bound = all))
    }

    @Test
    fun aSwipeTheIconHasNothingOnIsNotItsOwn() {
        assertNull(IconGesture.swipeOf(dx = 40f, dy = 0f, min = 30f, bound = setOf(IconGesture.LEFT)))
    }

    @Test
    fun eachGestureKeepsItsOwnAction() {
        var item = LauncherItem(id = "a", itemType = ItemType.APP)
        IconGesture.entries.forEach { item = item.withGesture(it, "target ${it.name}", "label ${it.name}") }
        IconGesture.entries.forEach {
            assertEquals("target ${it.name}", item.gestureTarget(it))
            assertEquals("label ${it.name}", item.gestureLabel(it))
        }
        assertEquals(all, item.boundGestures)
        assertNull(item.withGesture(IconGesture.LEFT, null, null).gestureTarget(IconGesture.LEFT))
    }

    @Test
    fun aSwipeToOpenFoldersSwipeUpIsBound() {
        val folder = LauncherItem(id = "f", itemType = ItemType.FOLDER, swipeToOpen = true)
        assertEquals(setOf(IconGesture.UP), folder.boundGestures)
    }

    @Test
    fun aFolderOpensOnItsOwnSwipeAndOnTheOpenFolderAction() {
        val open = ActionShortcut.encode(GestureAction.OPEN_FOLDER)
        val first = ActionShortcut.encode(GestureAction.LAUNCH_FOLDER_ITEM, "0")
        val folder = LauncherItem(id = "f", itemType = ItemType.FOLDER)
            .withGesture(IconGesture.DOUBLE_TAP, open, "Open folder")
            .withGesture(IconGesture.UP, first, "First item in folder")
        fun opening(item: LauncherItem) = IconGesture.entries.filter(item::opensFolderOn)

        assertEquals(listOf(IconGesture.DOUBLE_TAP), opening(folder))
        // Swipe to open takes the swipe up over, whatever it held.
        assertEquals(listOf(IconGesture.UP, IconGesture.DOUBLE_TAP), opening(folder.copy(swipeToOpen = true)))
        // Only a folder has one to open.
        assertEquals(emptyList<IconGesture>(), opening(folder.copy(itemType = ItemType.APP, swipeToOpen = true)))
    }
}
