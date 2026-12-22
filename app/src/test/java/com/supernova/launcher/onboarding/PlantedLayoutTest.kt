package com.supernova.launcher.onboarding

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Nebula: a new grid on the first run plants the home screen again only while
// it is still as planted.
class PlantedLayoutTest {

    private fun app(id: String, pkg: String, x: Int = 0, y: Int = 0, dock: Int? = null) = LauncherItem(
        id = id,
        itemType = ItemType.APP,
        container = if (dock != null) ContainerType.DOCK else ContainerType.WORKSPACE,
        rank = dock ?: 0,
        cellX = x,
        cellY = y,
        label = pkg,
        packageName = pkg,
        className = "$pkg.Main"
    )

    private val planted = listOf(app("a", "dialer", dock = 0), app("b", "mail", x = 0, y = 5))

    @Test
    fun theSameLayoutBuiltAgainIsStillPlanted() {
        val rebuilt = listOf(app("x", "mail", x = 0, y = 5), app("y", "dialer", dock = 0))
            .map { it.copy(label = "${it.label} in another language") }
        assertTrue(PlantedLayout.isPlanted(rebuilt, planted))
    }

    @Test
    fun anIconMovedAddedOrRemovedIsTheUsersLayout() {
        val moved = listOf(planted[0], planted[1].copy(cellX = 2))
        assertFalse(PlantedLayout.isPlanted(moved, planted))
        assertFalse(PlantedLayout.isPlanted(planted + app("c", "camera", x = 3, y = 3), planted))
        assertFalse(PlantedLayout.isPlanted(planted.take(1), planted))
    }

    // A foldable planted folded and opened since: the layout is still the
    // phone's, though the screen asking is a tablet's.
    @Test
    fun aLayoutPlantedForTheOtherScreenIsStillPlanted() {
        val tabletLayout = listOf(app("t", "mail", dock = 0), app("u", "calendar", dock = 1))
        val plantedFor = { tablet: Boolean -> if (tablet) tabletLayout else planted }
        assertTrue(PlantedLayout.isPlantedForEither(planted, plantedFor))
        assertTrue(PlantedLayout.isPlantedForEither(tabletLayout, plantedFor))
        val moved = listOf(planted[0], planted[1].copy(cellX = 2))
        assertFalse(PlantedLayout.isPlantedForEither(moved, plantedFor))
    }

    // Nothing planted yet: the planting itself fills it, with the search bar
    // and the smart folders.
    @Test
    fun anEmptyHomeScreenIsNotPlantedOver() {
        assertFalse(PlantedLayout.isPlanted(emptyList(), emptyList()))
    }
}
