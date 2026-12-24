package com.supernova.launcher.data

import com.supernova.launcher.modes.LauncherModes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class NewFoldersTest {

    private fun folder(name: String, order: Int = Int.MAX_VALUE) =
        DrawerGroup(name, setOf("0/$name/M"), order, DrawerGroupType.FOLDER)

    private fun foldersIn(groups: List<DrawerGroup>) =
        DrawerGroupOrder.sorted(groups).filter { it.type == DrawerGroupType.FOLDER }.map { it.name }

    @Test
    fun theNewestIsFirstAndTheOthersKeepTheirOrder() {
        val one = NewFolders.added(listOf(folder("B", 1), folder("A", 2)), folder("Z"), tab = null)
        assertEquals(listOf("Z", "B", "A"), foldersIn(one))
        assertEquals(listOf("Y", "Z", "B", "A"), foldersIn(NewFolders.added(one, folder("Y"), tab = null)))
        val byName = NewFolders.added(listOf(folder("B"), folder("A")), folder("Z"), tab = null)
        assertEquals(listOf("Z", "A", "B"), foldersIn(byName))
    }

    @Test
    fun itsPlaceComesBackFromTheStore() {
        val added = NewFolders.added(emptyList(), folder("Z"), tab = null).single()
        assertEquals(added, DrawerGroup.decode(added.encode()))
    }

    @Test
    fun onlyTheTabItWasMadeInHoldsIt() {
        val games = DrawerGroup("Games", setOf("0/a/A"))
        val work = DrawerGroup("Work", setOf("0/b/B"))
        val groups = NewFolders.added(listOf(games, work), folder("Racing"), tab = "Games")
        val (held, other) = groups.filter { it.type == DrawerGroupType.TAB }
        assertEquals(listOf("Racing"), TabFolders.inTab(held, groups).map { it.name })
        assertEquals(work, other)
        assertEquals(games.members, held.members - TabFolders.keyOf("Racing"))
    }

    // Unknown to a tab's own order, it would be the last row.
    @Test
    fun inATabsOwnOrderItStandsWhereTheAppItWasMadeOnDoes() {
        val order = listOf("0/a/A", "folder/x", "0/b/B")
        assertEquals(listOf("0/a/A", "folder/x", "folder/new", "0/b/B"), NewFolders.placed(order, "new", "0/b/B"))
        assertEquals(listOf("folder/new") + order, NewFolders.placed(order, "new", onto = null))
        // An app newer than the order is among the last ones, and so is it.
        assertEquals(order, NewFolders.placed(order, "new", "0/c/C"))
    }

    // Undo of a folder made by a drag, as LauncherViewModel.takeBackDrawerFolder has it.
    @Test
    fun undoneTheTabAndItsOrderAreAsTheyWere() {
        val stored = listOf(DrawerGroup("Games", setOf("0/a/A", "0/b/B")), folder("Tools", 3))
        val made = folder("Racing")
        val added = NewFolders.added(stored, made, tab = "Games")
        assertEquals(stored, TabFolders.forgotten(added.filterNot { it.id == made.id }, made.id))
        val order = listOf("0/a/A", "folder/Tools", "0/b/B")
        assertEquals(order, NewFolders.unplaced(NewFolders.placed(order, made.id, "0/b/B"), made.id))
        assertEquals(order, NewFolders.unplaced(NewFolders.placed(order, made.id, "0/c/C"), made.id))
    }

    private val mail = LauncherItem(
        id = "mail", itemType = ItemType.APP, page = 1, cellX = 2, cellY = 3, packageName = "m", className = "m.M"
    )
    private val maps = LaunchableApp("maps", "maps.M", "Maps") to "new"

    @Test
    fun onHomeItTakesTheIconsPlaceWithTheIconFirst() {
        val before = LauncherModel(items = listOf(mail, mail.copy(id = "other", cellX = 0)))
        val after = NewFolders.around(before, "mail", "f" to "Daily", listOf(maps))
        val made = after.items.single { it.id == "f" }
        assertEquals(listOf(1, 2, 3), listOf(made.page, made.cellX, made.cellY))
        assertEquals("Daily", made.label)
        val members = after.items.filter { it.folderId == "f" }.sortedBy { it.rank }
        assertEquals(listOf("mail", "new"), members.map { it.id })
        assertEquals(4, LauncherModes.itemsOf(after).size)
    }

    @Test
    fun oneAppAloneMakesNoFolder() {
        val before = LauncherModel(items = listOf(mail))
        assertSame(before, NewFolders.around(before, "mail", "f" to "Daily", emptyList()))
    }
}
