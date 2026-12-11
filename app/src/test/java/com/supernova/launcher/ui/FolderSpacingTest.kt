package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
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
}
