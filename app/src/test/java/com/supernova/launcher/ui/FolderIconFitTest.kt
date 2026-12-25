package com.supernova.launcher.ui

import com.supernova.launcher.ui.FolderIconFit.Outline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// At 100 no app of a folder's icon is cut by its plate, whatever the shape.
class FolderIconFitTest {

    private val circle = outline(List(120) {
        val angle = it * 2 * PI / 120
        0.5 * cos(angle) to 0.5 * sin(angle)
    })

    // IconShape's: four curves, each handle 0.92 of the way to its corner.
    private val squircle = outline(
        listOf(0 to -1, 1 to 0, 0 to 1, -1 to 0, 0 to -1).zipWithNext().flatMap { (from, to) ->
            val corner = from.first + to.first to from.second + to.second
            List(30) { step -> curve(step / 30.0, from, corner, to) }
        }
    )
    private val hexagon = outline(
        listOf(0.0 to -0.5, 0.5 to -0.25, 0.5 to 0.25, 0.0 to 0.5, -0.5 to 0.25, -0.5 to -0.25)
    )
    private val square = outline(listOf(-0.5 to -0.5, 0.5 to -0.5, 0.5 to 0.5, -0.5 to 0.5))

    private fun outline(points: List<Pair<Double, Double>>) =
        Outline(points.flatMap { listOf(it.first.toFloat(), it.second.toFloat()) }.toFloatArray())

    private fun curve(
        t: Double,
        from: Pair<Int, Int>,
        corner: Pair<Int, Int>,
        to: Pair<Int, Int>
    ): Pair<Double, Double> {
        fun at(a: Int, c: Int, b: Int): Double {
            val out = a + (c - a) * 0.92
            val back = b + (c - b) * 0.92
            val s = 1 - t
            return (s * s * s * a + 3 * s * s * t * out + 3 * s * t * t * back + t * t * t * b) / 2
        }
        return at(from.first, corner.first, to.first) to at(from.second, corner.second, to.second)
    }

    // Each arrangement with a plate, First app larger as null.
    private val arrangements = FolderPreviewStyle.entries.filter { it.hasPlate } + null

    private fun fit(style: FolderPreviewStyle?, count: Int, plate: Outline, icon: Outline = plate) =
        FolderIconFit.of(style ?: FolderPreviewStyle.GRID, style == null, count, plate, icon)

    // Those a full folder draws smaller, in thousandths of their usual size.
    private fun shrunk(plate: Outline, icon: Outline = plate) = arrangements
        .associateWith { Math.round(fit(it, 16, plate, icon) * 1000) }.filterValues { it < 1000 }

    @Test
    fun noAppCrossesThePlateAtTheUsualSize() {
        val pairs = listOf(circle, squircle, hexagon, square).flatMap { plate ->
            listOf(circle, squircle, hexagon, square).map { plate to it }
        }
        for ((plate, icon) in pairs) for (style in arrangements) for (count in 1..16) {
            val scale = fit(style, count, plate, icon)
            val apps = FolderIconApps.of(style ?: FolderPreviewStyle.GRID, style == null, count)
            val room = apps.flatMap { it.corners(icon) }.minOf { (x, y) -> plate.roomFor(x * scale, y * scale) }
            assertTrue("$style of $count at $scale has $room", room >= 0.995f)
        }
    }

    private fun FolderIconApps.App.corners(icon: Outline) = icon.points.toList().chunked(2) { (left, top) ->
        val turned = cos(turn).toFloat() to sin(turn).toFloat()
        val across = left * turned.first - top * turned.second
        val down = left * turned.second + top * turned.first
        x + across * side to y + down * side
    }

    // Round icons on a round plate: 3 x 3, its corners 0.515 out, and by a
    // hair Grid in a grid, 0.503.
    @Test
    fun onARoundPlateOnlyTheSmallAppsInTheCornersAreDrawnSmaller() {
        assertEquals(
            mapOf(
                FolderPreviewStyle.GRID_3X3 to 972, FolderPreviewStyle.GRID_AUTO to 972,
                FolderPreviewStyle.GRID_NESTED to 994
            ),
            shrunk(circle)
        )
        // The same as the folder fills; Auto is 2 x 2 up to four apps.
        for (count in 1..9) {
            assertEquals(0.972f, fit(FolderPreviewStyle.GRID_3X3, count, circle), 0.001f)
            assertEquals(if (count <= 4) 1f else 0.972f, fit(FolderPreviewStyle.GRID_AUTO, count, circle), 0.001f)
        }
    }

    // Up to four apps it is the Grid, whatever its small ones need later.
    @Test
    fun aGridInAGridIsFittedAsTheGridUntilItIsFull() {
        for (icon in listOf(circle, squircle, hexagon, square)) for (count in 1..4) {
            val grid = fit(FolderPreviewStyle.GRID, count, circle, icon)
            assertEquals(grid, fit(FolderPreviewStyle.GRID_NESTED, count, circle, icon), 0f)
        }
    }

    @Test
    fun aSquarePlateHoldsThemAllAsTheyAre() {
        for (icon in listOf(circle, squircle, hexagon, square)) {
            assertEquals(emptyMap<Any?, Int>(), shrunk(square, icon))
        }
        assertEquals(emptyMap<Any?, Int>(), shrunk(squircle))
    }

    // Squarer icons than the plate reach farther into its corners; a
    // hexagon's own corners are cut too.
    @Test
    fun otherShapesAreFittedByTheirOwnOutlines() {
        assertEquals(
            mapOf(
                FolderPreviewStyle.GRID_3X3 to 928, FolderPreviewStyle.GRID_AUTO to 928,
                FolderPreviewStyle.FIRST_CORNER to 977, FolderPreviewStyle.TRAIL to 960,
                FolderPreviewStyle.GRID_NESTED to 963, null to 964
            ),
            shrunk(circle, squircle)
        )
        assertEquals(
            mapOf(
                FolderPreviewStyle.GRID_3X3 to 929, FolderPreviewStyle.GRID_AUTO to 929,
                FolderPreviewStyle.FIRST_CORNER to 977, FolderPreviewStyle.FIRST_ARC to 985,
                FolderPreviewStyle.HALO to 989, FolderPreviewStyle.TRAIL to 990,
                FolderPreviewStyle.GRID_NESTED to 946, null to 926
            ),
            shrunk(hexagon)
        )
        assertEquals(930, shrunk(circle, square)[FolderPreviewStyle.GRID])
    }

    // The size set is of what fits, so a style held at what it has room for
    // is held later when it is drawn smaller.
    @Test
    fun theLargestSizeCountsFromWhatFits() {
        val style = FolderPreviewStyle.RADIAL
        assertEquals(129, FolderAppSize.drawn(150, style, false))
        assertEquals(134, FolderAppSize.drawn(150, style, false, fit = fit(style, 9, circle, square)))
        assertEquals(100, FolderAppSize.drawn(100, style, false, fit = 0.8f))
    }

    // First in front and First with a badge have no plate to cross.
    @Test
    fun aStyleWithNoPlateKeepsItsSize() {
        for (style in FolderPreviewStyle.entries.filterNot { it.hasPlate }) for (count in 1..2) {
            assertEquals("$style", 1f, fit(style, count, circle, square), 0f)
        }
    }
}
