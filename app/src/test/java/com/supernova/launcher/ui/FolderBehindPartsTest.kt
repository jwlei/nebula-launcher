package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderBehindPartsTest {

    private val window = LauncherPrefs(folderMode = FolderMode.WINDOW)
    private val set = window.copy(folderDim = DIM, folderBehindBlur = BLUR)

    private fun LauncherPrefs.picked(parts: FolderBehindParts) = LauncherPreferences.applied(this, parts.writes(this))

    private fun drawn(prefs: LauncherPrefs, mode: FolderMode = FolderMode.WINDOW) =
        FolderBehind.dimOf(prefs, mode, FolderOver.HOME) to FolderBehind.blurOf(prefs, FolderOver.HOME)

    // Stored before there was a choice: the two amounts alone, 0 for off.
    @Test
    fun anOldSetupReadsAsWhatItShows() {
        val old = mapOf(
            window.copy(folderDim = 0) to FolderBehindParts.NOTHING,
            window.copy(folderDim = DIM) to FolderBehindParts.DARKEN,
            window.copy(folderBehindBlur = BLUR) to FolderBehindParts.BLUR,
            set to FolderBehindParts.DARKEN_AND_BLUR
        )
        for ((prefs, parts) in old) {
            assertEquals(parts, FolderBehindParts.of(prefs))
            assertEquals(prefs.folderDim.coerceAtLeast(0) to prefs.folderBehindBlur, drawn(prefs))
        }
    }

    // Never set: none round a window, full screen's own shade behind one.
    @Test
    fun anUnsetShadeReadsByTheWayOfOpening() {
        assertEquals(FolderBehindParts.NOTHING, FolderBehindParts.of(window))
        val full = LauncherPrefs(folderMode = FolderMode.IMMERSIVE)
        assertEquals(FolderBehindParts.DARKEN, FolderBehindParts.of(full))
        // Off and on again it is still the way of opening's.
        val off = full.picked(FolderBehindParts.NOTHING)
        assertEquals(0 to 0, drawn(off, FolderMode.IMMERSIVE))
        assertEquals(FolderBehind.DIM_AUTO, off.picked(FolderBehindParts.DARKEN).folderDim)
    }

    @Test
    fun eachChoiceReadsBackAndDrawsItsPartsAlone() {
        for (parts in FolderBehindParts.entries) {
            val now = set.picked(parts)
            assertEquals(parts, FolderBehindParts.of(now))
            assertEquals((if (parts.darkens) DIM else 0) to (if (parts.blurs) BLUR else 0), drawn(now))
        }
    }

    @Test
    fun aPartSwitchedOffAndOnHasItsAmountAndPlaceBack() {
        val placed = DrawerExtras.with(set) { copy(folderBlurIn = FolderBehindIn.HOME) }
        val back = placed.picked(FolderBehindParts.NOTHING).picked(FolderBehindParts.DARKEN_AND_BLUR)
        assertEquals(placed, back)
    }

    @Test
    fun aPartWithNoAmountStartsWithOneThatShows() {
        val both = window.copy(folderDim = 0).picked(FolderBehindParts.DARKEN_AND_BLUR)
        assertEquals(FolderBehindParts.START_DIM to FolderBehindParts.START_BLUR, drawn(both))
        // The one not picked is left as it was.
        assertEquals(0, window.picked(FolderBehindParts.DARKEN).folderBehindBlur)
        assertEquals(FolderBehind.DIM_AUTO, window.picked(FolderBehindParts.BLUR).folderDim)
    }

    // The row's reset, and its undo.
    @Test
    fun aResetGoesBackToTheDefaultAndItsUndoToWhatWasSet() {
        val was = set.picked(FolderBehindParts.BLUR)
        val reset = LauncherPreferences.applied(was, FolderBehindParts.restored(was, from = window))
        assertEquals(FolderBehindParts.NOTHING, FolderBehindParts.of(reset))
        assertEquals(FolderBehind.DIM_AUTO, reset.folderDim)
        assertEquals(was, LauncherPreferences.applied(reset, FolderBehindParts.restored(reset, from = was)))
    }

    private companion object {
        const val DIM = 30
        const val BLUR = 60
    }
}
