package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderArrangement
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SwipeIcon
import com.supernova.launcher.ui.FolderBehindIn
import com.supernova.launcher.ui.FolderMode
import kotlin.test.Test
import kotlin.test.assertEquals

// Which row a folded folder preview opens over.
class PreviewFolderRowsTest {

    private val prefs = LauncherPrefs()
    private val noPlate = DrawerExtras.with(prefs) { copy(folderIconPlate = false) }
    private val other = FolderArrangement.CHOICES.last { it != FolderArrangement.of(prefs) }

    @Test
    fun aChangeOnTheFoldersPageIsToldOnceByItsRow() {
        val rows = PreviewFolderRows()
        fun changedBy(next: LauncherPrefs) = rows.follow("folders", next, null)
        assertEquals(0, changedBy(prefs))
        assertEquals(R.string.folder_icon_plate, changedBy(noPlate))
        assertEquals(0, changedBy(noPlate))
        val shaded = noPlate.copy(folderMode = FolderMode.WINDOW, folderDim = 40)
        val off = DrawerExtras.with(shaded) { copy(folderDimOff = true) }
        changedBy(shaded)
        assertEquals(R.string.folder_behind, changedBy(off))
        changedBy(noPlate)
        val dimmed = DrawerExtras.with(noPlate) { copy(folderDimIn = FolderBehindIn.DRAWER) }
        assertEquals(R.string.folder_behind_dim_in, changedBy(dimmed))
        assertEquals(R.string.folder_behind_dim_in, changedBy(noPlate))
        val blurred = DrawerExtras.with(noPlate) { copy(folderBlurIn = FolderBehindIn.HOME) }
        assertEquals(R.string.folder_behind_blur_in, changedBy(blurred))
        assertEquals(R.string.folder_behind_blur_in, changedBy(noPlate))
        // What has no row in those groups.
        assertEquals(0, changedBy(noPlate.copy(badges = !prefs.badges)))
        val outlined = noPlate.copy(folderIconOutline = !prefs.folderIconOutline)
        assertEquals(R.string.folder_icon_appearance, changedBy(outlined))
    }

    @Test
    fun aFoldersOwnPageTellsItsOwnRows() {
        val rows = PreviewFolderRows()
        fun changedBy(look: FolderLook) = rows.follow("one", prefs, look)
        assertEquals(0, changedBy(FolderLook()))
        assertEquals(R.string.folder_icon_apps, changedBy(FolderLook(iconApps = other)))
        val shows = FolderLook(iconApps = other, swipeIcon = SwipeIcon.entries.last())
        assertEquals(R.string.swipe_icon_shows, changedBy(shows))
        assertEquals(R.string.folder_icon_plate, changedBy(shows.copy(iconPlate = false)))
        // Back to the Folders page's.
        assertEquals(R.string.folder_icon_apps, changedBy(shows.copy(iconPlate = false, iconApps = null)))
    }

    // Opened on another page, or come back to, nothing was changed there.
    @Test
    fun anotherPageStartsAnew() {
        val rows = PreviewFolderRows()
        rows.follow("folders", prefs, null)
        assertEquals(0, rows.follow("one", noPlate, FolderLook()))
        assertEquals(0, rows.follow(null, prefs, null))
        assertEquals(0, rows.follow("folders", prefs, null))
        assertEquals(R.string.folder_icon_plate, rows.follow("folders", noPlate, null))
    }
}
