package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderBehindPartsTest {

    private val window = LauncherPrefs(folderMode = FolderMode.WINDOW)
    private val full = LauncherPrefs(folderMode = FolderMode.IMMERSIVE)
    private val set = window.copy(folderDim = DIM, folderBehindBlur = BLUR)

    // As the rows store it, and read back.
    private fun stored(from: LauncherPrefs, to: LauncherPrefs) =
        LauncherPreferences.applied(from, FolderBehindParts.writes(to))

    private fun LauncherPrefs.pick(parts: FolderBehindParts) = stored(this, parts.picked(this))
    private fun LauncherPrefs.dimBar(amount: Int) = stored(this, FolderBehindParts.withDim(this, amount))
    private fun LauncherPrefs.blurBar(amount: Int) = stored(this, FolderBehindParts.withBlur(this, amount))

    private fun bars(prefs: LauncherPrefs) = FolderBehind.dimOf(prefs) to FolderBehind.blurOf(prefs)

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
            assertEquals(bars(prefs), drawn(prefs))
        }
    }

    // Stored by the build whose bars stopped at 1 and went with their part:
    // a part off is a mark over its amount.
    @Test
    fun aSetupWithAPartMarkedOffReadsAsThatPartAtNone() {
        val marked = set.copy(drawerExtras = """{"folderDimOff":true,"folderBlurIn":"HOME"}""")
        assertEquals(FolderBehindParts.BLUR, FolderBehindParts.of(marked))
        assertEquals(0 to BLUR, bars(marked))
        assertEquals(0 to BLUR, drawn(marked))
        assertEquals(DIM to BLUR, bars(marked.pick(FolderBehindParts.DARKEN_AND_BLUR)))
        val both = set.copy(drawerExtras = """{"folderDimOff":true,"folderBlurOff":true}""")
        assertEquals(FolderBehindParts.NOTHING, FolderBehindParts.of(both))
        assertEquals(0 to 0, bars(both))
    }

    // Never set: none round a window, full screen's own shade behind one.
    // The bar shows it, and off and on again it is still not set.
    @Test
    fun anUnsetShadeReadsByTheWayOfOpening() {
        assertEquals(0, FolderBehind.dimOf(window))
        assertEquals(FolderBehindParts.NOTHING, FolderBehindParts.of(window))
        assertEquals(FolderBehind.FULL_SCREEN_DIM, FolderBehind.dimOf(full))
        assertEquals(FolderBehindParts.DARKEN, FolderBehindParts.of(full))
        for (off in listOf(full.pick(FolderBehindParts.NOTHING), full.dimBar(0))) {
            assertEquals(0 to 0, bars(off))
            assertEquals(0 to 0, drawn(off, FolderMode.IMMERSIVE))
            assertEquals(FolderBehind.DIM_AUTO, off.pick(FolderBehindParts.DARKEN).folderDim)
        }
        // Another part leaves it so too.
        assertEquals(FolderBehind.DIM_AUTO, full.pick(FolderBehindParts.DARKEN_AND_BLUR).folderDim)
    }

    @Test
    fun eachChoiceSetsTheBars() {
        for (parts in FolderBehindParts.entries) {
            val now = set.pick(parts)
            assertEquals(parts, FolderBehindParts.of(now))
            assertEquals((if (parts.darkens) DIM else 0) to (if (parts.blurs) BLUR else 0), bars(now))
            assertEquals(bars(now), drawn(now))
        }
    }

    @Test
    fun theChoiceFollowsTheBars() {
        assertEquals(FolderBehindParts.BLUR, FolderBehindParts.of(set.dimBar(0)))
        assertEquals(FolderBehindParts.DARKEN, FolderBehindParts.of(set.blurBar(0)))
        assertEquals(FolderBehindParts.NOTHING, FolderBehindParts.of(set.dimBar(0).blurBar(0)))
        assertEquals(FolderBehindParts.DARKEN, FolderBehindParts.of(window.dimBar(1)))
        assertEquals(FolderBehindParts.DARKEN_AND_BLUR, FolderBehindParts.of(set.dimBar(0).dimBar(1)))
    }

    @Test
    fun allDarkWithNoBlurCanBeSetAndTheOtherWayRound() {
        val dark = window.blurBar(0).dimBar(100)
        assertEquals(100 to 0, bars(dark))
        assertEquals(100 to 0, drawn(dark))
        assertEquals(0 to 100, drawn(dark.dimBar(0).blurBar(100)))
    }

    // By the choice or by its bar.
    @Test
    fun aPartTurnedOffAndOnHasItsAmountAndPlaceBack() {
        val placed = DrawerExtras.with(set) { copy(folderBlurIn = FolderBehindIn.HOME) }
        assertEquals(placed, placed.pick(FolderBehindParts.NOTHING).pick(FolderBehindParts.DARKEN_AND_BLUR))
        assertEquals(placed, placed.dimBar(0).blurBar(0).pick(FolderBehindParts.DARKEN_AND_BLUR))
    }

    @Test
    fun aPartWithNoAmountStartsWithOneThatShows() {
        val both = window.copy(folderDim = 0).pick(FolderBehindParts.DARKEN_AND_BLUR)
        assertEquals(FolderBehindParts.START_DIM to FolderBehindParts.START_BLUR, drawn(both))
        // The one not picked is left as it was.
        assertEquals(0, window.pick(FolderBehindParts.DARKEN).folderBehindBlur)
        assertEquals(FolderBehind.DIM_AUTO, window.pick(FolderBehindParts.BLUR).folderDim)
    }

    // A row's reset, and its undo.
    @Test
    fun aResetGoesBackToTheDefaultAndItsUndoToWhatWasSet() {
        fun back(prefs: LauncherPrefs, from: LauncherPrefs) =
            stored(prefs, FolderBehindParts.blurFrom(FolderBehindParts.dimFrom(prefs, from), from))
        val was = set.pick(FolderBehindParts.BLUR)
        val reset = back(was, from = window)
        assertEquals(FolderBehindParts.NOTHING, FolderBehindParts.of(reset))
        assertEquals(FolderBehind.DIM_AUTO, reset.folderDim)
        assertEquals(was, back(reset, from = was))
    }

    private companion object {
        const val DIM = 30
        const val BLUR = 60
    }
}
