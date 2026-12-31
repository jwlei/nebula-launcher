package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.ui.BarWidth
import com.jwlei.nebula.ui.IndexFill
import kotlin.test.Test
import kotlin.test.assertEquals

class SurfaceSpacingTest {

    @Test
    fun aDockFromBeforeHasBothSidesAlike() {
        val prefs = LauncherPrefs(dock = DockPrefs(dockPaddingV = 8, dockMargin = 20))
        assertEquals(8, SurfaceSpacing.dockBottomPadding(prefs))
        assertEquals(20, SurfaceSpacing.dockBottomMargin(prefs))
    }

    // Moving the icons down from the top edge must not move the bottom one.
    @Test
    fun movingOneSideLeavesTheOther() {
        val padded = SurfaceSpacing.withDockTopPadding(LauncherPrefs(dock = DockPrefs(dockPaddingV = 8)), 30)
        assertEquals(30, padded.dock.dockPaddingV)
        assertEquals(8, SurfaceSpacing.dockBottomPadding(padded))

        val moved = SurfaceSpacing.withDockSideMargin(padded.withDock { copy(dockMargin = 20) }, 0)
        assertEquals(0, moved.dock.dockMargin)
        assertEquals(20, SurfaceSpacing.dockBottomMargin(moved))
        assertEquals(8, SurfaceSpacing.dockBottomPadding(moved))
    }

    // Its Side and Bottom margin rows (SurfaceTemplate) read what it draws
    // until they are set, and one set leaves the others.
    @Test
    fun theIndexKeepsItsSpacingUntilItIsSet() {
        fun spacing(change: (Spacing) -> Spacing) =
            SurfaceSpacing.index(SurfaceSpacing.with(LauncherPrefs(), SurfaceId.INDEX, change))
                .let { listOf(it.side, it.foot, it.gap, it.rowGap) }

        assertEquals(listOf(24, 16, 12, 16), spacing { it }, "unset")
        assertEquals(listOf(24, 16, 4, 4), spacing { it.copy(gap = 4) }, "gap")
        assertEquals(listOf(24, 40, 12, 16), spacing { it.copy(marginBottom = 40) }, "bottom margin")
        val rows = SurfaceSpacing.INDEX_UNSET
        assertEquals(listOf<Int?>(24, 16), listOf(rows.marginSide, rows.marginBottom), "its rows")
    }

    // The home bar's side is stored once it is another than what it has unset.
    @Test
    fun theHomeBarsSideIsUnsetUntilItIsAnother() {
        assertEquals(SurfaceSpacing.BAR_SIDE, SurfaceSpacing.barSide(LauncherPrefs(), screenDp = 400))
        val set = BarWidth.withHomeSide(LauncherPrefs(), 30)
        assertEquals(30, SurfaceSpacing.barSide(set, screenDp = 400))
        assertEquals(LauncherPrefs(), BarWidth.withHomeSide(set, SurfaceSpacing.BAR_SIDE))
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
    fun spacingIsNoPartOfASurfacesStyle() {
        val prefs = SurfaceSpacing.with(LauncherPrefs(), SurfaceId.DOCK) { it.copy(marginBottom = 5) }
        val config = StyleConfig.decode(prefs.colors.styleConfig)
        assertEquals(false, config.isOwn(SurfaceId.DOCK))

        // Back to nothing set, the config is as it was.
        assertEquals("", SurfaceSpacing.with(prefs, SurfaceId.DOCK) { Spacing() }.colors.styleConfig)
    }
}
