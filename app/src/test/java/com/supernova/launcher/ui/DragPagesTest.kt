package com.supernova.launcher.ui

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// A drag held past the last page adds one, and one that drops nothing takes
// it away again.
class DragPagesTest {

    private fun app(id: String, page: Int, container: ContainerType = ContainerType.WORKSPACE) =
        LauncherItem(id = id, itemType = ItemType.APP, container = container, page = page)

    private val twoPages = LauncherModel(items = listOf(app("a", 0), app("b", 1)), pageCount = 2)

    private fun DragPages.pastTheLast(model: LauncherModel = twoPages) =
        ask(model, page = model.pageCount - 1, count = model.pageCount, forward = true)

    private fun DragPages.Added?.numbers() = this?.let { it.page to it.count }

    @Test
    fun aCancelledDragTakesAwayThePageItAdded() {
        val pages = DragPages()
        assertEquals(2 to 3, pages.pastTheLast().numbers())
        assertEquals(2 to 3, pages.ended(dropped = false).numbers())
        // And only once.
        assertNull(pages.ended(dropped = false))
    }

    @Test
    fun beforeTheFirstPageItIsTheFirst() {
        val pages = DragPages()
        assertEquals(0 to 3, pages.ask(twoPages, page = 0, count = 2, forward = false).numbers())
        assertEquals(0 to 3, pages.ended(dropped = false).numbers())
    }

    @Test
    fun aDropLeavesItToTheEmptyPageRule() {
        val pages = DragPages()
        pages.pastTheLast()
        assertNull(pages.ended(dropped = true))
        // The next drag starts anew.
        assertNull(pages.ended(dropped = false))
        assertEquals(2 to 3, pages.pastTheLast().numbers())
    }

    @Test
    fun noPageBesideAnEmptyOne() {
        // The dock's icon and a folder's app hold no page.
        val emptyLast = LauncherModel(
            items = listOf(app("a", 0), app("d", 1, ContainerType.DOCK), app("m", 1, ContainerType.FOLDER)),
            pageCount = 2
        )
        assertNull(DragPages().pastTheLast(emptyLast))
        val pages = DragPages()
        pages.pastTheLast()
        assertNull(pages.pastTheLast(twoPages.copy(pageCount = 3)))
    }

    @Test
    fun noPagePastTheLimit() {
        val full = LauncherRepository.MAX_PAGES
        assertNull(DragPages().pastTheLast(LauncherModel(items = listOf(app("a", full - 1)), pageCount = full)))
    }
}
