package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LabelPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withLabels
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// A letter's apps in Search by index, set out as the drawer's or on their own.
class IndexAppsTest {

    private val drawer = LauncherPrefs(
        drawer = DrawerPrefs(
            drawerColumns = 6,
            drawerRows = 8,
            drawerMatchDesktop = false,
            drawerIconScale = 1.3f,
            drawerPaddingH = 10,
            drawerLabels = false,
            drawerSort = DrawerSort.MOST_USED
        ),
        labels = LabelPrefs(
            labelConfig = LabelConfig().with(LabelContext.DRAWER, LabelOverride(size = 15)).encode()
        )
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
        val looks = LabelConfig.decode(own.labels.labelConfig)
        val changed = own.withLabels {
            copy(labelConfig = looks.with(LabelContext.INDEX, LabelOverride(size = 11)).encode())
        }

        assertEquals(15, looks.of(LabelContext.INDEX).size)
        val drawn = assertNotNull(IndexApps.of(changed)).over(changed)
        assertEquals(11, LabelConfig.decode(drawn.labels.labelConfig).of(LabelContext.DRAWER).size)
        assertEquals(15, LabelConfig.decode(changed.labels.labelConfig).of(LabelContext.DRAWER).size)
    }

    // As small as the drawer's own bar goes.
    @Test
    fun theyFollowTheDrawersSmallestIcons() {
        val smallest = drawer.withDrawer { copy(drawerIconScale = 0.5f) }

        assertEquals(0.5f, IndexApps.look(smallest).drawer.drawerIconScale)
        assertEquals(50, IndexApps.stored(IndexApps.withOwn(smallest, true)).iconSize)
    }

    @Test
    fun aPagedDrawerStartsThemAsAGrid() {
        fun started(style: DrawerStyle) =
            IndexApps.stored(IndexApps.withOwn(drawer.withDrawer { copy(drawerStyle = style) }, true)).style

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

    private fun picked(sort: DrawerSort) =
        IndexApps.with(drawer) { copy(letterSort = sort, first = 3, line = false) }

    // The order picked under a letter is stored beside the layout, and is none.
    @Test
    fun withOnlyAnOrderPickedTheirLayoutStillStartsFromTheDrawers() {
        val own = assertNotNull(IndexApps.of(IndexApps.withOwn(picked(DrawerSort.INSTALL_DATE), true)))

        assertEquals(listOf(6, 130, 10), listOf(own.columns, own.iconSize, own.paddingH))
        assertEquals(Triple(DrawerSort.INSTALL_DATE, 3, false), Triple(own.letterSort, own.first, own.line))
    }

    @Test
    fun anOrderPutBackLeavesNoLayoutBehind() {
        val order = picked(DrawerSort.INSTALL_DATE)
        // The line still off is no layout either.
        val back = IndexApps.with(order) { copy(letterSort = null, first = LetterGroups.ALL) }

        assertEquals(6, IndexApps.of(IndexApps.withOwn(back, true))?.columns)
    }

    // With the layout itself still as the index comes.
    @Test
    fun labelsOfTheirOwnComeBackToo() {
        val own = IndexApps.withOwn(LauncherPrefs(), true)
        val looks = LabelConfig.decode(own.labels.labelConfig).with(LabelContext.INDEX, LabelOverride(size = 11))
        val off = IndexApps.withOwn(own.withLabels { copy(labelConfig = looks.encode()) }, false)

        val again = IndexApps.withOwn(off, true)
        assertEquals(11, LabelConfig.decode(again.labels.labelConfig).of(LabelContext.INDEX).size)
    }

    @Test
    fun theOrderIsTheOnePickedElseTheLayoutsElseTheDrawers() {
        val own = IndexApps.with(IndexApps.withOwn(drawer, true)) { copy(sort = DrawerSort.INSTALL_DATE) }

        assertEquals(DrawerSort.MOST_USED, IndexApps.letterOrder(drawer))
        assertEquals(DrawerSort.INSTALL_DATE, IndexApps.letterOrder(own))
        assertEquals(DrawerSort.MOST_USED, IndexApps.letterOrder(IndexApps.withOwn(own, false)))
        assertEquals(
            DrawerSort.ALPHA_REVERSE,
            IndexApps.letterOrder(IndexApps.with(own) { copy(letterSort = DrawerSort.ALPHA_REVERSE) })
        )
        assertEquals(DrawerSort.ALPHA, IndexApps.letterOrder(drawer.withDrawer {
            copy(drawerSort = DrawerSort.CUSTOM)
        }))
    }

    @Test
    fun theDrawerItselfStaysAsItIs() {
        val prefs = IndexApps.with(IndexApps.withOwn(drawer, true)) { copy(columns = 3, rows = 4, iconSize = 80) }
        val drawn = assertNotNull(IndexApps.of(prefs)).over(prefs)

        assertEquals(listOf(6, 8), listOf(prefs.drawer.drawerColumns, prefs.drawer.drawerRows))
        assertEquals(listOf(3, 4), listOf(drawn.drawer.drawerColumns, drawn.drawer.drawerRows))
        assertEquals(1.3f to 0.8f, prefs.drawer.drawerIconScale to drawn.drawer.drawerIconScale)
    }

    // Also with a layout and labels of their own kept from before.
    @Test
    fun followingThemTheyAreDrawnAsTheDrawersAre() {
        val kept = IndexApps.with(IndexApps.withOwn(drawer, true)) { copy(columns = 3, iconSize = 80) }
        val labels = LabelConfig.decode(kept.labels.labelConfig).with(LabelContext.INDEX, LabelOverride(size = 11))
        val look = IndexApps.look(IndexApps.withOwn(kept.withLabels { copy(labelConfig = labels.encode()) }, false))

        assertEquals(6 to 1.3f, look.drawer.drawerColumns to look.drawer.drawerIconScale)
        assertEquals(15, LabelConfig.decode(look.labels.labelConfig).of(LabelContext.DRAWER).size)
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
    fun `a wide screen on its side goes past twelve`() {
        val most = DrawerColumns.most(wide = true)
        assertEquals(16, IndexApps.columns(set = 8, width = 2160, minCell = 108, portraitWidth = 1080, most = most))
        assertEquals(12, IndexApps.columns(set = 8, width = 2160, minCell = 108, portraitWidth = 1080))
    }
}
