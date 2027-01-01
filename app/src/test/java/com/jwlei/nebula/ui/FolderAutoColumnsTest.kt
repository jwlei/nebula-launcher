package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withFolders
import org.junit.Assert.assertEquals
import org.junit.Test

// Auto folder columns follow the folder's size (#517).
class FolderAutoColumnsTest {

    private fun columns(count: Int, fits: Int = 5) = FolderPopup.autoColumns(count, fits)

    @Test
    fun smallFoldersKeepTheirOldGrid() {
        assertEquals(2, columns(1))
        assertEquals(2, columns(4))
        assertEquals(3, columns(5))
        assertEquals(3, columns(9))
        assertEquals(4, columns(12))
        assertEquals(4, columns(16))
    }

    @Test
    fun bigFoldersGoSquareAsFarAsTheScreenFits() {
        assertEquals(5, columns(25))
        assertEquals(5, columns(36))
        assertEquals(6, columns(36, fits = 6))
        assertEquals(4, columns(25, fits = 3))
    }

    // Labels beside the icons (#68).
    private fun beside(count: Int, set: Int = 0, fits: Int = 2, upright: Boolean = true) =
        FolderTile.besideColumns(set, count, fits, upright)

    @Test
    fun labelsBesideTheIconsMakeAList() {
        assertEquals(1, beside(1))
        assertEquals(1, beside(6))
        assertEquals(2, beside(7))
        assertEquals(2, beside(40))
        assertEquals(3, beside(9, fits = 5, upright = false))
    }

    @Test
    fun setColumnsGoNoNarrowerThanTheirLabelsNeed() {
        assertEquals(1, beside(12, set = 1))
        assertEquals(2, beside(3, set = 2))
        assertEquals(2, beside(12, set = 5))
        assertEquals(1, beside(12, set = 5, fits = 0))
    }

    @Test
    fun hiddenLabelsAreNotBeside() {
        val right = LauncherPrefs().withFolders { copy(folderLabelAt = FolderLabelAt.RIGHT) }
        assertEquals(FolderLabelAt.RIGHT, FolderLabelAt.of(right))
        assertEquals(FolderLabelAt.BELOW, FolderLabelAt.of(right.withFolders { copy(folderLabels = false) }))
    }
}
