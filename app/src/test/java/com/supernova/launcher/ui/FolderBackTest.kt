package com.supernova.launcher.ui

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Back from a folder inside a folder goes out one folder at a time.
class FolderBackTest {

    private fun among(vararg ids: String): (String) -> String? = { id -> id.takeIf { it in ids } }

    private fun through(vararg ids: String) = ids.map { OuterFolder(it) }

    @Test
    fun backGoesToTheFolderItWasOpenedFrom() {
        assertEquals(FolderBack.Step("a", null, emptyList()), FolderBack.step(through("a"), among("a", "b")))
    }

    @Test
    fun aThirdLevelGoesBackOneAtATime() {
        val find = among("a", "b", "c")
        val first = FolderBack.step(through("a", "b"), find)
        assertEquals(FolderBack.Step("b", null, through("a")), first)
        val second = FolderBack.step(first!!.outer, find)
        assertEquals(FolderBack.Step("a", null, emptyList()), second)
        assertNull(FolderBack.step(second!!.outer, find))
    }

    @Test
    fun theFolderComesBackWhereItWasScrolledTo() {
        val place = FolderPlace(scrolled = null, page = 1)
        val outer = listOf(OuterFolder("a", place), OuterFolder("b"))
        assertEquals(place, FolderBack.step(outer, among("a"))?.place)
    }

    @Test
    fun anOuterFolderThatIsGoneJustCloses() {
        assertNull(FolderBack.step(through("a"), among("b")))
    }

    @Test
    fun aMiddleFolderThatIsGoneIsPassedOver() {
        assertEquals(FolderBack.Step("a", null, emptyList()), FolderBack.step(through("a", "b"), among("a", "c")))
    }

    @Test
    fun aFolderNotInsideAnotherHasNowhereToGoBackTo() {
        assertNull(FolderBack.action(emptyList(), among("a")) { })
    }

    @Test
    fun theOuterFolderIsLookedUpAsBackIsPressed() {
        var name: String? = "old"
        val opened = mutableListOf<String>()
        val back = FolderBack.action(through("a"), { name }) { opened += it.folder }
        name = "new"
        back?.invoke()
        name = null
        back?.invoke()
        assertEquals(listOf("new"), opened)
    }

    @Test
    fun aDrawerFolderCountsWhileItHasSomethingToShow() {
        val group = DrawerGroup(name = "G", members = emptySet(), id = "g")
        assertEquals(group, FolderBack.drawerFolder(listOf(group), "g") { true })
        assertNull(FolderBack.drawerFolder(listOf(group), "g") { false })
        assertNull(FolderBack.drawerFolder(listOf(group), "x") { true })
    }

    @Test
    fun aHomeFolderCountsWhileItHoldsSomething() {
        val folder = LauncherItem(id = "f", itemType = ItemType.FOLDER)
        val app = LauncherItem(id = "a", itemType = ItemType.APP, container = ContainerType.FOLDER, folderId = "f")
        assertEquals(folder, FolderBack.homeFolder(listOf(folder, app), "f"))
        assertNull(FolderBack.homeFolder(listOf(folder), "f"))
        assertNull(FolderBack.homeFolder(listOf(app), "f"))
    }
}
