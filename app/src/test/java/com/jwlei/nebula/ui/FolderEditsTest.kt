package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.ui.FolderEditSheet.IconChoice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// What a folder's Edit page writes for a change, for a placed folder, a
// launcher action and a drawer's group: only what was changed.
class FolderEditsTest {
    private val folder = LauncherItem(id = "f", itemType = ItemType.FOLDER, label = "Games")
    private val action = LauncherItem(id = "a", itemType = ItemType.SHORTCUT, label = "Lock")
    private val group = DrawerGroup(name = "Work", members = emptySet())
    private val games = edit("Games")
    private val work = edit("Work")
    private val lock = edit("Lock")

    private fun edit(name: String, hide: Boolean = false, icon: IconChoice = IconChoice(null, null, null, false)) =
        EditableFolder.Edit(name, hide, icon)

    @Test
    fun `a page left as it opened writes nothing`() {
        assertTrue(FolderEdits.placed(true, games, games).isEmpty())
        assertTrue(FolderEdits.group(work, edit("Work"), withLabel = true).isEmpty())
    }

    @Test
    fun `a placed folder's name may be cleared, an action's and a group's stay`() {
        assertEquals("", FolderEdits.placedName(folder, ""))
        assertEquals("Lock", FolderEdits.placedName(action, ""))
        assertEquals("Work", FolderEdits.groupName(group, ""))
        assertEquals(listOf(FolderWrite.Rename("")), FolderEdits.placed(true, games, edit("")))
        // Cleared and so kept: nothing to write.
        assertTrue(FolderEdits.placed(false, lock, edit(FolderEdits.placedName(action, ""))).isEmpty())
        assertTrue(FolderEdits.group(work, edit(FolderEdits.groupName(group, "")), withLabel = true).isEmpty())
    }

    @Test
    fun `hide label is a folder's, and a group's only where the sheet has the row`() {
        assertEquals(listOf(FolderWrite.HideLabel(true)), FolderEdits.placed(true, games, edit("Games", hide = true)))
        assertTrue(FolderEdits.placed(false, lock, edit("Lock", hide = true)).isEmpty())
        assertEquals(
            listOf(FolderWrite.HideLabel(true)), FolderEdits.group(work, edit("Work", hide = true), withLabel = true)
        )
        assertTrue(FolderEdits.group(work, edit("Work", hide = true), withLabel = false).isEmpty())
    }

    @Test
    fun `a photo stands alone and a pack icon is written whole`() {
        val photo = IconChoice("pack", "name", "base64", raw = true)
        assertEquals(
            listOf(FolderWrite.Icon(null, null, "base64", raw = true), FolderWrite.IconRaw(true)),
            FolderEdits.placed(true, games, edit("Games", icon = photo))
        )
        val picked = IconChoice("pack", "name", null, raw = false)
        assertEquals(
            listOf(FolderWrite.Icon("pack", "name", null, raw = false)),
            FolderEdits.group(work, edit("Work", icon = picked), withLabel = false)
        )
    }

    @Test
    fun `reshape off is dropped with the icon it was for`() {
        // Raw only means something on an icon of its own.
        val none = IconChoice(null, null, null, raw = true)
        assertTrue(FolderEdits.placed(true, games, edit("Games", icon = none)).isEmpty())
        assertTrue(FolderEdits.group(work, edit("Work", icon = none), withLabel = false).isEmpty())
    }

    // Each write is told from the one before, not from how the page opened.
    @Test
    fun `a name typed back to the first one is written again`() {
        assertEquals(listOf(FolderWrite.Rename("Games")), FolderEdits.placed(true, edit("Play"), games))
        assertEquals(listOf(FolderWrite.Rename("Work")), FolderEdits.group(edit("Office"), work, withLabel = true))
    }
}
