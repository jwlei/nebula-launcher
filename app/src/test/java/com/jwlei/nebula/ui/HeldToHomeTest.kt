package com.jwlei.nebula.ui

import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeldToHomeTest {

    private val spot = LauncherViewModel.FreeSpot(page = 1, cellX = 2, cellY = 3)

    private fun item(id: String, page: Int = 1, container: ContainerType = ContainerType.WORKSPACE) = LauncherItem(
        id = id, itemType = ItemType.APP, container = container, page = page, cellX = 2, cellY = 3, label = id
    )

    @Test
    fun `undo finds the item that was added`() {
        val items = listOf(item("other page", page = 0), item("new"))
        assertEquals("new", HeldToHome.added(items, before = setOf("other page"), spot)?.id)
    }

    @Test
    fun `undo leaves alone what was there before`() {
        assertNull(HeldToHome.added(listOf(item("old")), before = setOf("old"), spot))
    }

    @Test
    fun `let go over its own place, a held item asks for no lock`() {
        val place = HeldPlace(left = 100, top = 200, wide = 50, high = 60)
        assertTrue(place.has(100f, 200f))
        assertTrue(place.has(149f, 259f))
        assertFalse(place.has(150f, 230f))
        assertFalse(place.has(120f, 199f))
    }
}
