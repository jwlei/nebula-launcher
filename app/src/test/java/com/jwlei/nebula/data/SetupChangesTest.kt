package com.jwlei.nebula.data

import com.jwlei.nebula.data.SetupChanges.Part
import com.jwlei.nebula.ui.theme.AccentColor
import com.jwlei.nebula.ui.theme.ColorPreset
import com.jwlei.nebula.ui.theme.ColorPresets
import com.jwlei.nebula.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

// Which parts of a setup a card says differ from the one in use.
class SetupChangesTest {

    private val home = LauncherItem(id = "maps", itemType = ItemType.APP, label = "Maps", packageName = "com.maps")
    private val docked = LauncherItem(id = "box", itemType = ItemType.FOLDER, container = ContainerType.DOCK)
    private val inDock =
        LauncherItem(id = "mail", itemType = ItemType.APP, container = ContainerType.FOLDER, folderId = "box")
    private val model = LauncherModel(items = listOf(home, docked, inDock))
    private val prefs = LauncherPrefs()

    private fun changes(model: LauncherModel = this.model, prefs: LauncherPrefs = this.prefs) =
        SetupChanges.between(Setup(model, prefs), Setup(this.model, this.prefs))

    @Test
    fun theSameSetupHasNone() {
        assertEquals(emptyList<Part>(), changes())
        assertEquals(emptyList<Part>(), changes(model.copy(items = model.items.reversed())))
    }

    @Test
    fun anItemMovedOrAnotherGridIsTheHomeScreen() {
        assertEquals(listOf(Part.HOME), changes(model.copy(items = listOf(home.copy(cellX = 2), docked, inDock))))
        assertEquals(listOf(Part.HOME), changes(prefs = prefs.withHome { copy(gridCols = 4) }))
    }

    @Test
    fun whatADockFolderHoldsIsTheDock() {
        assertEquals(listOf(Part.DOCK), changes(model.copy(items = listOf(home, docked))))
        assertEquals(listOf(Part.DOCK), changes(prefs = prefs.withDock { copy(dockEnabled = false) }))
    }

    @Test
    fun namesThatFollowThePhonesLanguageAreNoChange() {
        assertEquals(emptyList<Part>(), changes(model.copy(items = listOf(home.copy(label = "Kart"), docked, inDock))))
        fun smart(name: String) = Setup(
            model, prefs.withDrawer {
                copy(drawerGroups = setOf(DrawerGroup(name, setOf("0/a/b"), smart = true).encode()))
            }
        )
        assertEquals(emptyList<Part>(), SetupChanges.between(smart("Games"), smart("Spill")))
    }

    @Test
    fun drawerTabsAreTheDrawer() {
        val groups = setOf(DrawerGroup("Work", emptySet()).encode())
        assertEquals(listOf(Part.DRAWER), changes(prefs = prefs.withDrawer { copy(drawerGroups = groups) }))
    }

    // Only a backup says whose the drawer dock's widgets are.
    @Test
    fun theDrawerDocksProvidersAreNoChange() {
        val extras = DrawerExtras(dock = DrawerDock(providers = mapOf(DrawerDock.widgetKey(7) to "com.clock/.Big")))
        assertEquals(emptyList<Part>(), changes(prefs = prefs.withDrawer { copy(drawerExtras = extras.encode()) }))
    }

    @Test
    fun coloursIconsAndAPresetAreTheLookAlone() {
        val preset = ColorPreset.entries.first { it != ColorPresets.of(prefs) }
        val worn = LauncherPreferences.applied(prefs, ColorPresets.writes(prefs, preset))
        listOf(
            prefs.withIcons { copy(iconPack = "com.pack") }, prefs.withColors { copy(themeMode = ThemeMode.DARK) },
            prefs.withColors { copy(accentColor = AccentColor.RED) }, worn
        ).forEach { assertEquals(listOf(Part.LOOK), changes(prefs = it)) }
    }

    @Test
    fun anythingElseIsOtherSettings() {
        assertEquals(listOf(Part.OTHER), changes(prefs = prefs.withHome {
            copy(infiniteScroll = !prefs.home.infiniteScroll)
        }))
        val named = model.copy(appOverrides = mapOf("0/com.maps/x" to AppOverride(customLabel = "Way")))
        assertEquals(listOf(Part.OTHER), changes(named))
    }

    @Test
    fun severalPartsAreToldInOrder() {
        val other = prefs
            .withIcons { copy(iconPack = "com.pack") }
            .withHome { copy(gridRows = 4, infiniteScroll = !prefs.home.infiniteScroll) }
        assertEquals(listOf(Part.HOME, Part.LOOK, Part.OTHER), changes(prefs = other))
    }
}
