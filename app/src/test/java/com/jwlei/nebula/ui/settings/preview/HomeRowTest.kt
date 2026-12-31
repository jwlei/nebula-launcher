package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRowTest {

    private fun item(id: String, x: Int, y: Int, type: ItemType = ItemType.APP) =
        LauncherItem(id = id, itemType = type, cellX = x, cellY = y)

    // The top row with icons, each at its column, a gap where it has none;
    // a widget above it does not count as a row of icons.
    @Test
    fun theTopRowOfIconsKeepsItsColumns() {
        val page = listOf(
            item("w", 0, 0, ItemType.WIDGET),
            item("b", 2, 1),
            item("a", 0, 1),
            item("c", 1, 3)
        )
        assertEquals(listOf("a", null, "b", null), HomeRow.firstRow(page, 4).map { it?.id })
    }

    // At the home screen's foot it is the bottom row with icons.
    @Test
    fun theLastRowIsTheBottomOneWithIcons() {
        val page = listOf(item("a", 0, 1), item("c", 1, 3), item("w", 0, 4, ItemType.WIDGET))
        assertEquals(listOf(null, "c"), HomeRow.lastRow(page, 2).map { it?.id })
        assertTrue(HomeRow.lastRow(emptyList(), 2).isEmpty())
    }

    @Test
    fun aPageWithoutIconsHasNoRow() {
        assertTrue(HomeRow.firstRow(listOf(item("w", 0, 0, ItemType.WIDGET)), 4).isEmpty())
        assertTrue(HomeRow.firstRow(emptyList(), 4).isEmpty())
    }

    // Icons past the strip's columns are left out.
    @Test
    fun columnsPastTheStripAreLeftOut() {
        assertEquals(listOf("a", null), HomeRow.firstRow(listOf(item("a", 0, 0), item("z", 5, 0)), 2).map { it?.id })
    }

    // The same seed picks the same apps, so a page visit keeps them.
    @Test
    fun theSameSeedPicksTheSameApps() {
        val apps = (1..30).toList()
        val first = HomeRow.random(apps, HomeRow.RANDOM_APPS, seed = 7L)
        assertEquals(HomeRow.RANDOM_APPS, first.size)
        assertEquals(first, HomeRow.random(apps, HomeRow.RANDOM_APPS, seed = 7L))
        assertNotEquals(first, HomeRow.random(apps, HomeRow.RANDOM_APPS, seed = 8L))
        assertEquals(2, HomeRow.random(listOf(1, 2), HomeRow.RANDOM_APPS, seed = 7L).size)
    }
}
