package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Test

// An app let go in a drawer tab out of an open folder is in the tab and no
// longer in the folder, and Undo leaves both as they were.
class FolderExitTest {

    private val app = "0/com.a/com.a.Main"

    private fun folder(name: String, vararg members: String) =
        DrawerGroup(name, members.toSet(), type = DrawerGroupType.FOLDER)

    private fun tab(name: String) = DrawerGroup(name, emptySet(), type = DrawerGroupType.TAB)

    @Test
    fun anAppLetGoInATabLeavesItsFolderForIt() {
        val groups = listOf(folder("Google", app, "0/b/b.B"), tab("Social"), tab("Games"))
        val after = FolderExit.takenOut(groups, app, folder = "Google", tab = "Social")
        assertEquals(listOf(setOf("0/b/b.B"), setOf(app), emptySet()), after.map { it.members })
    }

    @Test
    fun letGoInAllItOnlyLeavesItsFolder() {
        val groups = listOf(folder("Google", app), tab("Social"))
        val after = FolderExit.takenOut(groups, app, folder = "Google", tab = null)
        assertEquals(listOf(emptySet<String>(), emptySet()), after.map { it.members })
    }

    // A smart folder collects by itself again, and the app has its place back;
    // a name given meanwhile stays.
    @Test
    fun undoPutsItBackInItsPlace() {
        val before = folder("Google", app, "0/b/b.B").copy(memberOrder = listOf("0/b/b.B", app), smart = true)
        val after = FolderExit.takenOut(listOf(before), app, folder = "Google", tab = null)
            .map { it.copy(name = "Mail", memberOrder = listOf("0/b/b.B")) }
        assertEquals(listOf(before.copy(name = "Mail")), FolderExit.putBack(after, listOf(before)))
    }
}
