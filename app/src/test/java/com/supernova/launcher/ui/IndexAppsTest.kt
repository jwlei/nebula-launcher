package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// A letter's apps in Search by index, set out as the drawer's or on their own.
class IndexAppsTest {

    private val drawer = LauncherPrefs(
        drawerColumns = 6, drawerRows = 8, drawerMatchDesktop = false, drawerIconScale = 1.3f,
        drawerPaddingH = 10, drawerLabels = false, drawerSort = DrawerSort.MOST_USED,
        labelConfig = LabelConfig().with(LabelContext.DRAWER, LabelOverride(size = 15)).encode()
    )

    @Test
    fun theyFollowTheDrawerUntilSwitchedOff() {
        assertNull(IndexApps.of(LauncherPrefs()))
        assertNull(IndexApps.of(drawer))
    }

    @Test
    fun theirOwnLayoutStartsFromTheDrawers() {
        val own = assertNotNull(IndexApps.of(IndexApps.withOwn(drawer, true)))

        assertEquals(listOf(6, 130, 10), listOf(own.columns, own.iconSize, own.paddingH))
        assertEquals(DrawerSort.MOST_USED to false, own.sort to own.labels)
        // The drawer's rows share out a whole screen.
        assertEquals(0, own.rows)
    }

    @Test
    fun theirLabelsStartFromTheDrawersAndThenGoTheirOwnWay() {
        val own = IndexApps.withOwn(drawer, true)
        val looks = LabelConfig.decode(own.labelConfig)
        val changed = own.copy(labelConfig = looks.with(LabelContext.INDEX, LabelOverride(size = 11)).encode())

        assertEquals(15, looks.of(LabelContext.INDEX).size)
        val drawn = assertNotNull(IndexApps.of(changed)).over(changed)
        assertEquals(11, LabelConfig.decode(drawn.labelConfig).of(LabelContext.DRAWER).size)
        assertEquals(15, LabelConfig.decode(changed.labelConfig).of(LabelContext.DRAWER).size)
    }

    @Test
    fun aPagedDrawerStartsThemAsAGrid() {
        fun started(style: DrawerStyle) =
            IndexApps.stored(IndexApps.withOwn(drawer.copy(drawerStyle = style), true)).style

        assertEquals(DrawerStyle.VERTICAL_GRID, started(DrawerStyle.PAGED_GRID))
        assertEquals(DrawerStyle.VERTICAL_LIST, started(DrawerStyle.VERTICAL_LIST))
    }

    @Test
    fun followingAgainKeepsWhatWasSet() {
        val own = IndexApps.with(IndexApps.withOwn(drawer, true)) { copy(columns = 3) }
        val follows = IndexApps.withOwn(own, false)

        assertNull(IndexApps.of(follows))
        assertEquals(3, IndexApps.of(IndexApps.withOwn(follows, true))?.columns)
    }

    @Test
    fun theDrawerItselfStaysAsItIs() {
        val prefs = IndexApps.with(IndexApps.withOwn(drawer, true)) { copy(columns = 3, rows = 4, iconSize = 80) }
        val drawn = assertNotNull(IndexApps.of(prefs)).over(prefs)

        assertEquals(listOf(6, 8), listOf(prefs.drawerColumns, prefs.drawerRows))
        assertEquals(listOf(3, 4), listOf(drawn.drawerColumns, drawn.drawerRows))
        assertEquals(1.3f to 0.8f, prefs.drawerIconScale to drawn.drawerIconScale)
    }

    @Test
    fun columnsAreCountedAsTheDrawersAre() {
        assertEquals(5, IndexApps.columns(set = 0, width = 1080, minCell = 216))
        assertEquals(3, IndexApps.columns(set = 0, width = 300, minCell = 216))
        assertEquals(4, IndexApps.columns(set = 4, width = 1080, minCell = 216))
        // Landscape keeps a cell its size.
        assertEquals(8, IndexApps.columns(set = 4, width = 2160, minCell = 216, portraitWidth = 1080))
        assertEquals(12, IndexApps.columns(set = 8, width = 2160, minCell = 216, portraitWidth = 1080))
    }

    @Test
    fun hiddenAppsAreNotFoundUntilAskedFor() {
        assertFalse(SurfaceSpacing.findsHidden(LauncherPrefs()))
        val asked = SurfaceSpacing.with(LauncherPrefs(), SurfaceId.INDEX) { it.copy(findHidden = true) }
        assertTrue(SurfaceSpacing.findsHidden(asked))
    }
}
