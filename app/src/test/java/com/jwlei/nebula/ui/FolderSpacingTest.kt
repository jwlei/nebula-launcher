package com.jwlei.nebula.ui

import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals

class FolderSpacingTest {

    @Test
    fun aFolderNobodyChangedKeepsItsOldEdge() {
        assertEquals(12, FolderSpacing.of(LauncherPrefs()).cardPadH)
    }

    @Test
    fun theMarginSetIsTheEdge() {
        assertEquals(30, FolderSpacing(marginH = 30).cardPadH)
        assertEquals(0, FolderSpacing(marginV = 0).cardPadV)
    }

    @Test
    fun paddingAboveZeroSpreadsTheIconsButLeavesTheEdge() {
        assertEquals(20, FolderSpacing(paddingH = 16, marginH = 20).cardPadH)
    }

    @Test
    fun paddingBelowZeroStillDrawsTheEdgeInButNeverPastIt() {
        assertEquals(4, FolderSpacing(paddingH = -8, marginH = 12).cardPadH)
        assertEquals(0, FolderSpacing(paddingV = -16, marginV = 6).cardPadV)
    }

    // Nebula: the Folders page's Padding rows (SurfaceTemplate) read the old
    // margins until set, the one for top and bottom on both.
    @Test
    fun aFolderFromBeforeKeepsItsMarginsOnEverySide() {
        val spacing = FolderSpacing.of(LauncherPrefs(folders = FolderPrefs(folderMarginH = 20, folderMarginV = 8)))
        assertEquals(listOf(20, 8, 8), listOf(spacing.marginH, spacing.marginV, spacing.marginBottom))
        assertEquals(8, spacing.cardPadBottom)
    }

    @Test
    fun oneSideSetLeavesTheOthers() {
        val prefs = SurfaceSpacing.with(
            LauncherPrefs(folders = FolderPrefs(folderMarginH = 20, folderMarginV = 8)), SurfaceId.FOLDER
        ) {
            it.copy(paddingBottom = 30)
        }
        val spacing = FolderSpacing.of(prefs)
        assertEquals(listOf(20, 8, 30), listOf(spacing.marginH, spacing.marginV, spacing.marginBottom))
    }

    // A folder's own margin is over the page's rows, top and bottom alike.
    @Test
    fun aFoldersOwnMarginIsOverThePagesRows() {
        val page = SurfaceSpacing.with(LauncherPrefs(), SurfaceId.FOLDER) {
            it.copy(paddingTop = 30, paddingBottom = 30, paddingSide = 30)
        }
        val spacing = FolderSpacing.of(FolderLooks.prefs(page, FolderLook(marginV = 4)))
        assertEquals(listOf(30, 4, 4), listOf(spacing.marginH, spacing.marginV, spacing.marginBottom))
    }
}
