package com.supernova.launcher.ui

import com.supernova.launcher.R
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EditNotesTest {

    private val shown = LauncherPrefs(showLabels = true, dockLabels = true, drawerLabels = true, folderLabels = true)

    private fun placeIn(container: ContainerType) = EditPreviewLook.Place.of(
        LauncherItem(id = "app", itemType = ItemType.APP, container = container, folderId = "folder")
    )

    @Test
    fun hideLabelFollowsThePlaceTheIconIsIn() {
        val home = placeIn(ContainerType.WORKSPACE)
        val dock = placeIn(ContainerType.DOCK)
        val folder = placeIn(ContainerType.FOLDER)

        listOf(home, dock, folder).forEach { assertTrue(EditNotes.labelsShown(shown, it)) }
        assertFalse(EditNotes.labelsShown(shown.copy(showLabels = false), home))
        assertFalse(EditNotes.labelsShown(shown.copy(dockLabels = false), dock))
        assertFalse(EditNotes.labelsShown(shown.copy(folderLabels = false), folder))
    }

    @Test
    fun aFoldersOwnLabelsComeBeforeTheFoldersPages() {
        val folder = placeIn(ContainerType.FOLDER)

        assertTrue(EditNotes.labelsShown(shown.copy(folderLabels = false), folder, FolderLook(labels = true)))
        assertFalse(EditNotes.labelsShown(shown, folder, FolderLook(labels = false)))
    }

    @Test
    fun aDrawerAppsLabelCountsWhereverTheDrawerNamesIt() {
        val none = shown.copy(drawerLabels = false, folderLabels = false, drawerStyle = DrawerStyle.VERTICAL_GRID)

        assertFalse(EditNotes.drawerLabelsShown(none))
        assertTrue(EditNotes.drawerLabelsShown(none.copy(drawerLabels = true)))
        assertTrue(EditNotes.drawerLabelsShown(none.copy(folderLabels = true)))
        assertTrue(EditNotes.drawerLabelsShown(none.copy(drawerStyle = DrawerStyle.VERTICAL_LIST)))
    }

    @Test
    fun theSheetSaysWhatItsChangesReach() {
        assertEquals(R.string.edit_scope_home, EditNotes.scope(fromDrawer = false, shortcut = false))
        assertEquals(R.string.edit_scope_drawer, EditNotes.scope(fromDrawer = true, shortcut = false))
        assertNull(EditNotes.scope(fromDrawer = false, shortcut = true))
    }
}
