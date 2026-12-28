package com.supernova.launcher.ui

import com.supernova.launcher.ui.TileArrangement.Cell
import com.supernova.launcher.ui.TileArrangement.Tile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// An icon of more than one cell in its tile: how large it is drawn, and where
// its label goes.
class TileArrangementTest {

    private val cell = Cell(width = 216, height = 243, iconPx = 147, padPx = 11)

    // A plate's margin out to its cells, and its padding in to its icon.
    private class Plate(val margin: Int, val pad: Int)

    private fun of(
        spanX: Int, spanY: Int, cell: Cell = this.cell, labelled: Boolean = true, plate: Plate = Plate(0, cell.padPx)
    ) = TileArrangement.of(
        Tile(
            spanX * cell.width - 2 * plate.margin, spanY * cell.height - 2 * plate.margin,
            spanX.toFloat(), spanY.toFloat(), plate.pad
        ),
        cell, labelled
    )

    private val thin = Plate(margin = 8, pad = 11)

    private fun onPlate(spanX: Int, spanY: Int, cell: Cell = this.cell, labelled: Boolean = true) =
        of(spanX, spanY, cell, labelled, Plate(margin = 11, pad = 33))

    @Test
    fun `one cell is the grid's own icon`() = assertEquals(147, of(1, 1).iconPx)

    @Test
    fun `a 2x2 icon grows by a cell height, top and label on the rows' lines`() {
        val tile = of(2, 2)
        assertEquals(243 + 147, tile.iconPx)
        assertFalse(tile.beside)
        assertEquals(486 - 390 - 22, tile.labelRoomPx)
    }

    @Test
    fun `it is never wider than its tile less the padding`() =
        assertEquals(378, of(2, 2, Cell(200, 400, 147, 11)).iconPx)

    @Test
    fun `a dense grid shrinks it with the one-cell icons`() =
        assertEquals(317, of(2, 2, Cell(216, 243, 74, 6)).iconPx)

    @Test
    fun `the shorter side sets its size`() {
        assertEquals(147, of(4, 1).iconPx)
        assertEquals(216 - 22, of(1, 4).iconPx)
        assertEquals(390, of(3, 2).iconPx)
    }

    @Test
    fun `the label goes beside it from twice as wide as tall`() {
        assertTrue(of(2, 1).beside)
        assertTrue(of(4, 2).beside)
        assertFalse(of(3, 2).beside)
        assertFalse(of(1, 3).beside)
    }

    @Test
    fun `beside its label it leaves room for a name`() = assertEquals((864 * 0.4f).toInt(), of(4, 2).iconPx)

    @Test
    fun `with no label a wide tile has its icon in the middle`() = assertFalse(of(4, 1, labelled = false).beside)

    // On its plate, a margin in from its cells.
    @Test
    fun `a wide tile's icon stands in line with its column`() {
        assertEquals((216 - 147) / 2, of(4, 1).startPx, 1)
        assertEquals((216 - 147) / 2 - 8, of(4, 1, plate = thin).startPx, 1)
    }

    @Test
    fun `on its plate a row's icon keeps the grid's size`() = assertEquals(147, of(4, 1, plate = thin).iconPx)

    @Test
    fun `a plate doesn't shrink an icon it has room for`() {
        val narrow = Cell(width = 135, height = 250, iconPx = 113, padPx = 11)
        for ((spanX, spanY) in listOf(2 to 1, 4 to 1, 5 to 1, 4 to 2, 6 to 2)) {
            assertEquals(of(spanX, spanY).iconPx, onPlate(spanX, spanY).iconPx)
            assertEquals(of(spanX, spanY, narrow).iconPx, onPlate(spanX, spanY, narrow).iconPx)
        }
        assertEquals(of(3, 2, labelled = false).iconPx, onPlate(3, 2, labelled = false).iconPx)
    }

    // A row no taller than its icon: as near the plate's edge as in a cell.
    @Test
    fun `on a low plate the icon gives up no more than it has to`() =
        assertEquals(135 - 22 - 22, onPlate(4, 1, Cell(216, 135, 113, 11)).iconPx)

    @Test
    fun `an icon that fills its plate keeps the plate's padding`() =
        assertEquals(2 * 216 - 22 - 66, onPlate(2, 2).iconPx)

    private fun assertEquals(expected: Int, actual: Int, off: Int) =
        assertEquals(expected.toFloat(), actual.toFloat(), off.toFloat())
}
