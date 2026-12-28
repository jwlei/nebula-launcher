package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// What going back to a backup adds to and takes from the home screen and dock.
class PlacedDiffTest {

    private fun app(id: String, x: Int = 0, container: ContainerType = ContainerType.WORKSPACE) = LauncherItem(
        id = id, itemType = ItemType.APP, container = container, cellX = x,
        label = id, packageName = "com.$id", className = "com.$id.Main"
    )

    private fun setup(vararg items: LauncherItem) = Setup(LauncherModel(items = items.toList()), LauncherPrefs())

    private fun ids(items: List<LauncherItem>) = items.map { it.id }

    @Test
    fun whatOnlyOneOfThemHasIsAddedOrRemoved() {
        val now = setup(app("clock"), app("news"))
        val diff = PlacedDiff.home(setup(app("mail", 2), app("maps", 1), app("clock")), now)
        assertEquals(listOf("maps", "mail"), ids(diff.added))
        assertEquals(listOf("news"), ids(diff.removed))
        assertFalse(diff.moved || diff.edited)
    }

    @Test
    fun anotherIdIsTheSameItemAndASecondOneIsNot() {
        val now = setup(app("maps"))
        assertTrue(PlacedDiff.home(setup(app("maps").copy(id = "new")), now).added.isEmpty())
        assertEquals(1, PlacedDiff.home(setup(app("maps"), app("maps", 1).copy(id = "two")), now).added.size)
    }

    @Test
    fun theSameItemsElsewhereAreMovedAndOtherwiseEdited() {
        val now = setup(app("maps"))
        assertTrue(PlacedDiff.home(setup(app("maps", 3)), now).moved)
        val edited = PlacedDiff.home(setup(app("maps").copy(swipeAction = "com.a/b")), now)
        assertTrue(edited.edited && !edited.moved)
    }

    @Test
    fun theDockIsToldApartFromThePages() {
        val then = setup(app("maps"), app("phone", container = ContainerType.DOCK))
        val now = setup(app("maps"))
        assertEquals(listOf("phone"), ids(PlacedDiff.dock(then, now).added))
        assertTrue(PlacedDiff.home(then, now).added.isEmpty())
    }
}
