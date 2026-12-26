package com.supernova.launcher.data

import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.modes.ScreenGrid
import com.supernova.launcher.modes.ScreenKind
import com.supernova.launcher.modes.ScreenSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// A backup and the setup in use can each have been showing another home
// screen: what is compared is the same one of both, and the rest is told of
// as other screens and other styles.
class ComparedHomesTest {

    private fun app(name: String, x: Int = 0) = LauncherItem(
        id = name, itemType = ItemType.APP, cellX = x, label = name, packageName = "com.$name", className = "Main"
    )

    private fun home(vararg items: LauncherItem) = HomeLayout(items.toList())

    private val main = home(app("mail"), app("maps", 1))
    private val sideways = home(app("maps"))
    private val screens = ScreenSettings.edited(LauncherPrefs()) {
        copy(landscape = true, grids = mapOf(ScreenKind.LANDSCAPE.key to ScreenGrid(cols = 9)))
    }

    private fun upright(main: HomeLayout = this.main, sideways: HomeLayout = this.sideways) = LauncherModel(
        items = main.items, pageCount = main.pageCount,
        screens = mapOf(ScreenKind.LANDSCAPE.key to ScreenLayout(home = sideways))
    )

    private fun turned(main: HomeLayout = this.main, sideways: HomeLayout = this.sideways) = LauncherModel(
        items = sideways.items, pageCount = sideways.pageCount, screen = ScreenKind.LANDSCAPE.key,
        screens = mapOf("" to ScreenLayout(home = main))
    )

    private fun names(setup: Setup) = setup.model.items.map { it.label }

    @Test
    fun aBackupTakenUprightIsComparedSidewaysWithItsLayoutForThat() {
        val homes = ComparedHomes(Setup(upright(), screens), Setup(turned(), screens))
        val diff = PlacedDiff.home(homes.then, homes.now)

        assertTrue(diff.added.isEmpty() && diff.removed.isEmpty() && !diff.moved && !diff.edited)
        assertFalse(homes.otherScreens || homes.otherStyles)
        assertEquals(emptyList<SetupChanges.Part>(), SetupChanges.between(homes.then, homes.now))
        assertEquals(9, homes.then.prefs.gridCols)
        assertEquals(listOf("maps"), names(homes.shown))
    }

    @Test
    fun aChangeOnTheScreenThatWaitsIsAnotherScreens() {
        val homes = ComparedHomes(Setup(upright(main = home(app("mail"))), screens), Setup(turned(), screens))
        assertTrue(homes.otherScreens)
        assertTrue(PlacedDiff.home(homes.then, homes.now).added.isEmpty())

        // The main screen's grid with it, which this one's stands in for.
        val grid = ComparedHomes(Setup(upright(), screens.copy(gridCols = 4)), Setup(turned(), screens))
        assertTrue(grid.otherScreens)
    }

    @Test
    fun withoutAHomeScreenForItTheMainOnesAreCompared() {
        val before = Setup(LauncherModel(items = listOf(app("mail"))), LauncherPrefs())
        val homes = ComparedHomes(before, Setup(turned(), screens))

        assertEquals("", homes.screenKey)
        assertEquals(listOf("maps"), PlacedDiff.home(homes.then, homes.now).removed.map { it.label })
        assertEquals(listOf("mail"), names(homes.shown))
        // The landscape one is no longer there after it.
        assertTrue(homes.otherScreens)
    }

    @Test
    fun aScreenNotLaidOutYetIsACopyOfTheOneBeforeIt() {
        val homes = ComparedHomes(Setup(upright().copy(screens = emptyMap()), screens), Setup(turned(), screens))
        assertEquals(listOf("mail"), PlacedDiff.home(homes.then, homes.now).added.map { it.label })
    }

    @Test
    fun anotherStylesHomeScreenIsNotTakenForThisOnes() {
        val list = home(app("clock"))
        val inList = LauncherModel(
            items = list.items, mode = LauncherMode.LIST.name, layouts = mapOf(LauncherMode.GRID.name to main)
        )
        val listPrefs = HomeScreens.edited(LauncherPrefs()) { copy(experimental = true, mode = LauncherMode.LIST) }
        val inGrid = LauncherModel(items = main.items)

        val homes = ComparedHomes(Setup(inList, listPrefs), Setup(inGrid, LauncherPrefs()))
        val diff = PlacedDiff.home(homes.then, homes.now)
        assertTrue(diff.added.isEmpty() && diff.removed.isEmpty())
        // The restore brings the list's up, which this setup has not.
        assertEquals(listOf("clock"), names(homes.shown))
        assertTrue(homes.otherStyles)

        val both = ComparedHomes(
            Setup(inList, listPrefs),
            Setup(inGrid.copy(layouts = mapOf(LauncherMode.LIST.name to list)), LauncherPrefs())
        )
        assertFalse(both.otherStyles)
    }
}
