package com.supernova.launcher.ui

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.ui.AlignmentGuides.Box
import com.supernova.launcher.ui.AlignmentGuides.Edge
import com.supernova.launcher.ui.AlignmentGuides.Guide
import com.supernova.launcher.ui.AlignmentGuides.Rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The lines that show what a moved item is in line with (AlignmentGuides).
class AlignmentGuidesTest {

    // Its middle, 500 and 1000, is out of the way unless a test goes there.
    private val page = AlignmentGuides.Page(Box(0f, 0f, 1000f, 2000f), tolerance = 0.5f)

    private fun guides(moved: Box, vararg others: Box) = AlignmentGuides.of(moved, others.toList(), page, Rule.Moved)

    private fun vertical(moved: Box, vararg others: Box) = guides(moved, *others).filter { it.vertical }

    @Test
    fun inLineWithNothingItShowsNothing() {
        assertTrue(guides(Box(110f, 110f, 210f, 210f), Box(600f, 600f, 730f, 730f)).isEmpty())
    }

    // As wide and in line: one line through the centres, not three.
    @Test
    fun theSameWidthInLineIsOneCentreLine() {
        assertEquals(
            listOf(Guide(vertical = true, at = 150f, from = 200f, to = 700f, centre = true)),
            vertical(Box(100f, 600f, 200f, 700f), Box(100f, 100f, 200f, 200f))
        )
    }

    @Test
    fun centresOfDifferentWidthsMeet() {
        assertEquals(
            listOf(Guide(vertical = true, at = 150f, from = 200f, to = 700f, centre = true)),
            vertical(Box(100f, 600f, 200f, 700f), Box(50f, 100f, 250f, 200f))
        )
    }

    @Test
    fun oneSharedEdgeIsASolidLine() {
        assertEquals(
            listOf(Guide(vertical = true, at = 100f, from = 200f, to = 700f, centre = false)),
            vertical(Box(100f, 600f, 200f, 700f), Box(100f, 100f, 330f, 200f))
        )
    }

    @Test
    fun soIsOneItemsEndAtTheOthersStart() {
        assertEquals(
            listOf(Guide(vertical = true, at = 200f, from = 200f, to = 700f, centre = false)),
            vertical(Box(100f, 600f, 200f, 700f), Box(200f, 100f, 330f, 200f))
        )
    }

    @Test
    fun anEdgeAtAnothersCentreIsDashed() {
        assertEquals(
            listOf(Guide(vertical = true, at = 200f, from = 200f, to = 700f, centre = true)),
            vertical(Box(100f, 600f, 200f, 700f), Box(130f, 100f, 270f, 200f))
        )
    }

    @Test
    fun acrossThePageItWorksTheSame() {
        assertEquals(
            listOf(Guide(vertical = false, at = 650f, from = 100f, to = 270f, centre = true)),
            guides(Box(100f, 600f, 200f, 700f), Box(270f, 600f, 400f, 700f))
        )
    }

    // From end to end: to the near end of the nearest item each way, not along
    // it or on to the ones behind it.
    @Test
    fun aLineStopsAtTheNearestItemEachWay() {
        val column = listOf(100f, 300f, 900f, 1200f).map { Box(100f, it, 200f, it + 100f) }
        val line = vertical(Box(100f, 600f, 200f, 700f), *column.toTypedArray()).single()
        assertEquals(400f to 900f, line.from to line.to)
    }

    // With nothing between them there is only the moved item to run along.
    @Test
    fun besideATouchingItemItIsAsLongAsTheMoved() {
        val line = vertical(Box(100f, 600f, 200f, 700f), Box(100f, 700f, 330f, 800f)).single()
        assertEquals(600f to 700f, line.from to line.to)
    }

    // Centres first, then the nearest: two at most.
    @Test
    fun onlyTheBestTwoShow() {
        val moved = Box(100f, 600f, 200f, 700f)
        val centred = Box(50f, 1500f, 250f, 1600f)
        val nearRight = Box(170f, 720f, 200f, 760f)
        val farLeft = Box(100f, 100f, 330f, 200f)
        assertEquals(listOf(150f, 200f), vertical(moved, farLeft, nearRight, centred).map { it.at })
    }

    @Test
    fun halfADpApartIsInLineAndMoreIsNot() {
        assertEquals(1, vertical(Box(100f, 600f, 200f, 700f), Box(100.4f, 100f, 330f, 200f)).size)
        assertTrue(vertical(Box(100f, 600f, 200f, 700f), Box(100.6f, 100f, 330f, 200f)).isEmpty())
    }

    // The page's middle runs its whole length, unless even room marks it.
    @Test
    fun thePagesMiddleIsALineToo() {
        val centred = Box(400f, 100f, 600f, 300f)
        val middle = Guide(vertical = true, at = 500f, from = 0f, to = 2000f, centre = true, wholePage = true)
        assertEquals(listOf(middle), guides(centred))
        assertTrue(AlignmentGuides.of(centred, emptyList(), page.copy(evenAcross = true), Rule.Moved).isEmpty())
    }

    // Marked even across, the edges and the other way still show.
    @Test
    fun evenRoomHidesOnlyTheMiddleItMarks() {
        val moved = Box(400f, 600f, 600f, 800f)
        val other = Box(600f, 600f, 700f, 1300f)
        val shown = AlignmentGuides.of(moved, listOf(other), page.copy(evenAcross = true), Rule.Moved)
        assertEquals(listOf(true to 600f, false to 600f), shown.map { it.vertical to it.at })
    }

    // A plain icon or folder follows the grid and shows none; a widget, and an
    // icon larger than a cell, do.
    @Test
    fun aPlainIconHasNoGuides() {
        val icon = LauncherItem(
            id = "a", itemType = ItemType.APP, page = 0, cellX = 0, cellY = 0, label = "a",
            container = ContainerType.WORKSPACE
        )
        assertEquals(Rule.None, AlignmentGuides.moving(icon))
        assertEquals(Rule.None, AlignmentGuides.moving(icon.copy(itemType = ItemType.FOLDER)))
        assertEquals(Rule.None, AlignmentGuides.moving(null))
        assertEquals(Rule.Moved, AlignmentGuides.moving(icon.copy(spanX = 2)))
        assertEquals(Rule.Moved, AlignmentGuides.moving(icon.copy(itemType = ItemType.WIDGET)))
        val box = Box(100f, 600f, 200f, 700f)
        assertTrue(AlignmentGuides.of(box, listOf(Box(100f, 100f, 200f, 200f)), page, Rule.None).isEmpty())
    }

    // Resized, only the dragged edge is lined up, and its line goes on to the
    // furthest item it meets.
    @Test
    fun aResizedEdgeReachesTheFurthestItem() {
        val column = listOf(100f, 300f, 900f, 1200f).map { Box(200f, it, 330f, it + 100f) }
        val moved = Box(100f, 600f, 200f, 700f)
        assertEquals(
            listOf(Guide(vertical = true, at = 200f, from = 100f, to = 1300f, centre = false)),
            AlignmentGuides.of(moved, column, page, Rule.Resized(setOf(Edge.RIGHT)))
        )
        assertTrue(AlignmentGuides.of(moved, column, page, Rule.Resized(setOf(Edge.LEFT))).isEmpty())
    }

    // On the page's middle the edge's line is the page's.
    @Test
    fun aResizedEdgeOnThePagesMiddleRunsAcrossThePage() {
        assertEquals(
            listOf(Guide(vertical = true, at = 500f, from = 0f, to = 2000f, centre = true, wholePage = true)),
            AlignmentGuides.of(Box(100f, 600f, 500f, 700f), emptyList(), page, Rule.Resized(setOf(Edge.RIGHT)))
        )
    }

    // Its own centre in line with another's says nothing about the edge.
    @Test
    fun aResizeShowsNoCentreOfItsOwn() {
        val above = Box(50f, 100f, 250f, 200f)
        val edges = Rule.Resized(setOf(Edge.RIGHT, Edge.BOTTOM))
        assertTrue(AlignmentGuides.of(Box(100f, 600f, 200f, 700f), listOf(above), page, edges).isEmpty())
    }

    @Test
    fun aResizedCornerHasOneForEachEdge() {
        val others = listOf(Box(200f, 100f, 330f, 200f), Box(600f, 700f, 730f, 830f))
        assertEquals(
            listOf(true to 200f, false to 700f),
            AlignmentGuides.of(Box(100f, 600f, 200f, 700f), others, page, Rule.Resized(setOf(Edge.RIGHT, Edge.BOTTOM)))
                .map { it.vertical to it.at }
        )
    }

    // On another's centre, or the page's, a dragged edge's line is dashed.
    @Test
    fun aResizedEdgeOnACentreIsDashed() {
        val guide = AlignmentGuides.of(
            Box(100f, 600f, 200f, 700f), listOf(Box(130f, 100f, 270f, 200f)), page, Rule.Resized(setOf(Edge.RIGHT))
        ).single()
        assertEquals(Guide(vertical = true, at = 200f, from = 100f, to = 700f, centre = true), guide)
    }
}
