package com.jwlei.nebula.ui

import com.jwlei.nebula.R
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LabelPrefs
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.data.withLabels
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EditNotesTest {

    private val shown = LauncherPrefs(
        labels = LabelPrefs(showLabels = true), dock = DockPrefs(dockLabels = true),
        drawer = DrawerPrefs(drawerLabels = true), folders = FolderPrefs(folderLabels = true)
    )

    private fun placeIn(container: ContainerType) = EditPreviewLook.Place.of(
        LauncherItem(id = "app", itemType = ItemType.APP, container = container, folderId = "folder")
    )

    @Test
    fun hideLabelFollowsThePlaceTheIconIsIn() {
        val home = placeIn(ContainerType.WORKSPACE)
        val dock = placeIn(ContainerType.DOCK)
        val folder = placeIn(ContainerType.FOLDER)

        listOf(home, dock, folder).forEach { assertTrue(EditNotes.labelsShown(shown, it)) }
        assertFalse(EditNotes.labelsShown(shown.withLabels { copy(showLabels = false) }, home))
        assertFalse(EditNotes.labelsShown(shown.withDock { copy(dockLabels = false) }, dock))
        assertFalse(EditNotes.labelsShown(shown.withFolders { copy(folderLabels = false) }, folder))
    }

    @Test
    fun aFoldersOwnLabelsComeBeforeTheFoldersPages() {
        val folder = placeIn(ContainerType.FOLDER)

        assertTrue(
            EditNotes.labelsShown(shown.withFolders { copy(folderLabels = false) }, folder, FolderLook(labels = true))
        )
        assertFalse(EditNotes.labelsShown(shown, folder, FolderLook(labels = false)))
    }

    @Test
    fun aDrawerAppsLabelCountsWhereverTheDrawerNamesIt() {
        val none = shown
            .withDrawer { copy(drawerLabels = false, drawerStyle = DrawerStyle.VERTICAL_GRID) }
            .withFolders { copy(folderLabels = false) }

        assertFalse(EditNotes.drawerLabelsShown(none))
        assertTrue(EditNotes.drawerLabelsShown(none.withDrawer { copy(drawerLabels = true) }))
        assertTrue(EditNotes.drawerLabelsShown(none.withFolders { copy(folderLabels = true) }))
        assertTrue(EditNotes.drawerLabelsShown(none.withDrawer { copy(drawerStyle = DrawerStyle.VERTICAL_LIST) }))
    }

    @Test
    fun theSheetSaysWhatItsChangesReach() {
        assertEquals(R.string.edit_scope_home, EditNotes.scope(fromDrawer = false, shortcut = false))
        assertEquals(R.string.edit_scope_drawer, EditNotes.scope(fromDrawer = true, shortcut = false))
        assertNull(EditNotes.scope(fromDrawer = false, shortcut = true))
    }
}
