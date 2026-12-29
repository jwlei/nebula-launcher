package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.FolderArrangement
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SwipeIcon
import com.jwlei.nebula.data.withBadge
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.ui.FolderBehindParts
import com.jwlei.nebula.ui.FolderMode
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
        val shaded = noPlate.withFolders { copy(folderMode = FolderMode.WINDOW, folderDim = 40) }
        changedBy(shaded)
        assertEquals(R.string.folder_behind, changedBy(FolderBehindParts.NOTHING.picked(shaded)))
        changedBy(noPlate)
        // What has no row in those groups.
        assertEquals(0, changedBy(noPlate.withBadge { copy(badges = !prefs.badge.badges) }))
        val outlined = noPlate.withFolders { copy(folderIconOutline = !prefs.folders.folderIconOutline) }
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
