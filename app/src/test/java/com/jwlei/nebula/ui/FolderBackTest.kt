package com.jwlei.nebula.ui

import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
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
        val place = FolderPlace(scrolled = null, page = 1f)
        val outer = listOf(OuterFolder("a", place), OuterFolder("b"))
        assertEquals(place, FolderBack.step(outer, among("a"))?.place)
    }

    // Pages come back whole, also from a tap while one still turned.
    @Test
    fun aFolderScrolledSidewaysComesBackBetweenItsPages() {
        fun startOf(place: FolderPlace, paged: Boolean) =
            PagedGridLayoutManager(columns = 4, rows = 2).also { place.putBack(it, paged) }.startPage
        assertEquals(1.4f, startOf(FolderPlace(scrolled = null, page = 1.4f), paged = false))
        assertEquals(1f, startOf(FolderPlace(scrolled = null, page = 1.4f), paged = true))
        assertEquals(2f, startOf(FolderPlace(scrolled = null, page = 1.6f), paged = true))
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
