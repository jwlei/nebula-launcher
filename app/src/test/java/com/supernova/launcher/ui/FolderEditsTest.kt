package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.ui.FolderEditSheet.IconChoice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// What a folder's Edit sheet writes on Save, for a placed folder, a
// launcher action and a drawer's group: only what was changed.
class FolderEditsTest {
    private val folder = LauncherItem(id = "f", itemType = ItemType.FOLDER, label = "Games")
    private val action = LauncherItem(id = "a", itemType = ItemType.SHORTCUT, label = "Lock")
    private val group = DrawerGroup(name = "Work", members = emptySet())

    private fun iconOf(item: LauncherItem) =
        IconChoice(item.customIconPack, item.customIconName, item.iconBase64, item.iconRaw)

    private fun edit(name: String, hide: Boolean = false, icon: IconChoice = IconChoice(null, null, null, false)) =
        EditableFolder.Edit(name, hide, icon)

    @Test
    fun `a sheet saved as it opened writes nothing`() {
        assertTrue(FolderEdits.placed(folder, edit("Games", icon = iconOf(folder))).isEmpty())
        assertTrue(FolderEdits.group(group, edit("Work"), withLabel = true).isEmpty())
    }

    @Test
    fun `a placed folder's name may be cleared, an action's and a group's stay`() {
        assertEquals("", FolderEdits.placedName(folder, ""))
        assertEquals("Lock", FolderEdits.placedName(action, ""))
        assertEquals("Work", FolderEdits.groupName(group, ""))
        assertEquals(listOf(FolderWrite.Rename("")), FolderEdits.placed(folder, edit("")))
        // Cleared and so kept: nothing to write.
        assertTrue(FolderEdits.placed(action, edit(FolderEdits.placedName(action, ""))).isEmpty())
        assertTrue(FolderEdits.group(group, edit(FolderEdits.groupName(group, "")), withLabel = true).isEmpty())
    }

    @Test
    fun `hide label is a folder's, and a group's only where the sheet has the row`() {
        assertEquals(listOf(FolderWrite.HideLabel(true)), FolderEdits.placed(folder, edit("Games", hide = true)))
        assertTrue(FolderEdits.placed(action, edit("Lock", hide = true)).isEmpty())
        assertEquals(
            listOf(FolderWrite.HideLabel(true)), FolderEdits.group(group, edit("Work", hide = true), withLabel = true)
        )
        assertTrue(FolderEdits.group(group, edit("Work", hide = true), withLabel = false).isEmpty())
    }

    @Test
    fun `a photo stands alone and a pack icon is written whole`() {
        val photo = IconChoice("pack", "name", "base64", raw = true)
        assertEquals(
            listOf(FolderWrite.Icon(null, null, "base64", raw = true), FolderWrite.IconRaw(true)),
            FolderEdits.placed(folder, edit("Games", icon = photo))
        )
        val picked = IconChoice("pack", "name", null, raw = false)
        assertEquals(
            listOf(FolderWrite.Icon("pack", "name", null, raw = false)),
            FolderEdits.group(group, edit("Work", icon = picked), withLabel = false)
        )
    }

    @Test
    fun `reshape off is dropped with the icon it was for`() {
        // Raw only means something on an icon of its own.
        val none = IconChoice(null, null, null, raw = true)
        assertTrue(FolderEdits.placed(folder, edit("Games", icon = none)).isEmpty())
        assertTrue(FolderEdits.group(group, edit("Work", icon = none), withLabel = false).isEmpty())
    }
}
