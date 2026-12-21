package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.IndexFill
import kotlin.test.Test
import kotlin.test.assertEquals

class SurfaceSpacingTest {

    @Test
    fun aDockFromBeforeHasBothSidesAlike() {
        val prefs = LauncherPrefs(dockPaddingV = 8, dockMargin = 20)
        assertEquals(8, SurfaceSpacing.dockBottomPadding(prefs))
        assertEquals(20, SurfaceSpacing.dockBottomMargin(prefs))
    }

    // Moving the icons down from the top edge must not move the bottom one.
    @Test
    fun movingOneSideLeavesTheOther() {
        val padded = SurfaceSpacing.withDockTopPadding(LauncherPrefs(dockPaddingV = 8), 30)
        assertEquals(30, padded.dockPaddingV)
        assertEquals(8, SurfaceSpacing.dockBottomPadding(padded))

        val moved = SurfaceSpacing.withDockSideMargin(padded.copy(dockMargin = 20), 0)
        assertEquals(0, moved.dockMargin)
        assertEquals(20, SurfaceSpacing.dockBottomMargin(moved))
        assertEquals(8, SurfaceSpacing.dockBottomPadding(moved))
    }

    @Test
    fun theIndexKeepsItsSpacingUntilItIsSet() {
        val before = SurfaceSpacing.index(LauncherPrefs())
        assertEquals(listOf(24, 16, 12, 16), listOf(before.side, before.foot, before.gap, before.rowGap))

        val set = SurfaceSpacing.with(LauncherPrefs(), SurfaceId.INDEX) { it.copy(gap = 4) }
        val after = SurfaceSpacing.index(set)
        assertEquals(listOf(24, 16, 4, 4), listOf(after.side, after.foot, after.gap, after.rowGap))
    }

    // Its Side and Bottom margin rows (SurfaceTemplate) read what it draws
    // until they are set, and one set leaves the other.
    @Test
    fun theIndexsMarginRowsReadWhatItDrawsUntilSet() {
        val before = SurfaceSpacing.index(LauncherPrefs())
        val unset = SurfaceSpacing.INDEX_UNSET
        assertEquals(before.side to before.foot, unset.marginSide to unset.marginBottom)

        val set = SurfaceSpacing.with(LauncherPrefs(), SurfaceId.INDEX) { it.copy(marginBottom = 40) }
        val after = SurfaceSpacing.index(set)
        assertEquals(24 to 40, after.side to after.foot)
    }

    // The home bar's Side margin row reads what it draws until it is set.
    @Test
    fun theHomeBarsSideMarginRowReadsWhatItDrawsUntilSet() {
        assertEquals(SurfaceSpacing.barSide(LauncherPrefs()), SurfaceSpacing.BAR_UNSET.marginSide)
        val set = SurfaceSpacing.with(LauncherPrefs(), SurfaceId.SEARCH_BAR) { it.copy(marginSide = 30) }
        assertEquals(30, SurfaceSpacing.barSide(set))
    }

    @Test
    fun theIndexKeepsOneSizeFilledFromTheTop() {
        val before = SurfaceSpacing.index(LauncherPrefs())
        assertEquals(true to IndexFill.TOP, before.fixedSize to before.fill)

        val set = SurfaceSpacing.with(LauncherPrefs(), SurfaceId.INDEX) {
            it.copy(fixedSize = false, fill = IndexFill.CENTER)
        }
        val after = SurfaceSpacing.index(set)
        assertEquals(false to IndexFill.CENTER, after.fixedSize to after.fill)
    }

    @Test
    fun theIndexHasAButtonForEachNumberUntilTheyAreSetTogether() {
        assertEquals(false, SurfaceSpacing.numbersTogether(LauncherPrefs()))
        val set = SurfaceSpacing.with(LauncherPrefs(), SurfaceId.INDEX) { it.copy(numbersTogether = true) }
        assertEquals(true, SurfaceSpacing.numbersTogether(set))
    }

    @Test
    fun spacingIsNoPartOfASurfacesStyle() {
        val prefs = SurfaceSpacing.with(LauncherPrefs(), SurfaceId.DOCK) { it.copy(marginBottom = 5) }
        val config = StyleConfig.decode(prefs.styleConfig)
        assertEquals(false, config.isOwn(SurfaceId.DOCK))

        // Back to nothing set, the config is as it was.
        assertEquals("", SurfaceSpacing.with(prefs, SurfaceId.DOCK) { Spacing() }.styleConfig)
    }
}
