package com.supernova.launcher.ui

import com.supernova.launcher.data.IconGesture
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderTileSwipeHoldTest {
    @Test
    fun boundUpFlickStaysWithTheTile() {
        assertTrue(FolderTileSwipeHold.keeps(dx = 5f, dy = -30f, bound = setOf(IconGesture.UP)))
    }

    @Test
    fun unboundDirectionGoesBackToTheGrid() {
        assertFalse(FolderTileSwipeHold.keeps(dx = 5f, dy = 30f, bound = setOf(IconGesture.UP)))
        assertTrue(FolderTileSwipeHold.keeps(dx = 5f, dy = 30f, bound = setOf(IconGesture.DOWN)))
    }

    @Test
    fun sidewaysMoveGoesBackToTheGridForPaging() {
        assertFalse(FolderTileSwipeHold.keeps(dx = -30f, dy = -10f, bound = setOf(IconGesture.UP, IconGesture.DOWN)))
    }

    @Test
    fun aSidewaysSwipeTheTileBindsStaysTheTiles() {
        assertTrue(FolderTileSwipeHold.keeps(dx = -30f, dy = 5f, bound = setOf(IconGesture.LEFT)))
        assertFalse(FolderTileSwipeHold.keeps(dx = 30f, dy = 5f, bound = setOf(IconGesture.LEFT)))
    }
}
