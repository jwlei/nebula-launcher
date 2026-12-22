package com.supernova.launcher.modes

import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.AppUsage
import com.supernova.launcher.ui.DrawerOrder
import com.supernova.launcher.ui.DrawerSort
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

// When the A-Z list takes the order under its letters anew.
class ListOrderTest {

    private fun app(name: String, installed: Long = 0L) =
        LaunchableApp("com.$name", "Main", name, installTime = installed)

    private val apps = listOf(app("Mail"), app("Maps"), app("Music", installed = 5))
    private var opened = mapOf("Maps" to 4)

    private val order = ListOrder({ it.take(1) }) { list, sort ->
        DrawerOrder.sorted(list, sort, AppUsage(opened, emptyList()) { it.label })
    }

    private fun by(sort: DrawerSort, first: Int = 0) = HomeList(letterSort = sort, letterFirst = first)
    private fun shown() = order.rows.letter("M").mapNotNull { it.app?.label }

    @Test
    fun aLaunchMovesNothingUntilTheListIsBackInSight() {
        val list = by(DrawerSort.MOST_USED)
        order.follow(apps, list)
        assertEquals(listOf("Maps", "Mail", "Music"), shown())

        opened = mapOf("Maps" to 4, "Music" to 9)
        // The drawer, by use as well, hands over the same apps the other way.
        order.follow(apps.reversed(), list)
        assertEquals(listOf("Maps", "Mail", "Music"), shown())

        assertTrue(order.refresh())
        assertEquals(listOf("Music", "Maps", "Mail"), shown())
    }

    @Test
    fun anOrderByNameHasNothingToTakeAnew() {
        order.follow(apps, by(DrawerSort.ALPHA_REVERSE))
        val before = order.rows
        assertEquals(listOf("Music", "Maps", "Mail"), shown())
        assertFalse(order.refresh())
        assertSame(before, order.rows)
    }

    @Test
    fun itFollowsTheSettingsAndTheApps() {
        order.follow(apps, by(DrawerSort.ALPHA))
        assertEquals(listOf("Mail", "Maps", "Music"), shown())

        order.follow(apps, by(DrawerSort.INSTALL_DATE))
        assertEquals(listOf("Music", "Mail", "Maps"), shown())

        val more = apps + app("Meet", installed = 9)
        order.follow(more, by(DrawerSort.INSTALL_DATE))
        assertEquals(listOf("Meet", "Music", "Mail", "Maps"), shown())

        order.follow(more, by(DrawerSort.INSTALL_DATE, first = 1))
        assertEquals(listOf("Meet", "Mail", "Maps", "Music"), shown())
    }

    // As tiles, a row is as many apps as the grid has columns.
    @Test
    fun theFirstRowIsAsWideAsTheGrid() {
        opened = mapOf("Music" to 9, "Maps" to 4)
        val list = by(DrawerSort.MOST_USED, first = 1).copy(columns = 2)
        order.follow(apps, list)
        assertEquals(listOf("Music", "Mail", "Maps"), shown())

        order.follow(apps, list.copy(grid = true))
        assertEquals(listOf("Music", "Maps", "Mail"), shown())

        order.follow(apps, list.copy(grid = true, columns = 1))
        assertEquals(listOf("Music", "Mail", "Maps"), shown())
    }

    // How many go first is said of an order by use or date alone.
    @Test
    fun anOrderByNameTakesInEveryApp() {
        order.follow(apps, by(DrawerSort.ALPHA_REVERSE, first = 1))
        assertEquals(listOf("Music", "Maps", "Mail"), shown())
    }
}
