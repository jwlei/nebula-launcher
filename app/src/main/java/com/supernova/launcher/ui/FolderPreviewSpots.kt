package com.supernova.launcher.ui

import com.supernova.launcher.ui.FolderPreviewLayout.Spot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Nebula: the arrangements of a folder icon's apps with a large first one, for
// two apps or more, up to what FolderPreviewLayout gives each as its most.
// Sized so round icons stay clear of a round plate's edge.
internal object FirstLargeLayout {

    // The first at the left, up to three in a column at its right.
    fun beside(count: Int): List<Spot> {
        val small = count - 1
        val height = small * SIDE + (small - 1) * SIDE_GAP
        return listOf(Spot(left = 0.06f, top = 0.23f, size = 0.54f)) +
            List(small) { Spot(SIDE_LEFT, (1f - height) / 2 + it * (SIDE + SIDE_GAP), SIDE) }
    }

    // A 3 x 3 grid, the first over its top left four cells: the others stand
    // in the right column and the bottom row, even about the corner between
    // them, which is used for an odd one.
    fun corner(count: Int): List<Spot> {
        val step = CELL + CELL_GAP
        fun cell(column: Int, row: Int) = Spot(PADDING + column * step, PADDING + row * step, CELL)
        val small = count - 1
        val used = 2 - small / 2..1
        val odd = if (small % 2 == 1) listOf(cell(2, 2)) else emptyList()
        return listOf(Spot(PADDING, PADDING, CELL + step)) +
            used.map { cell(2, it) } + used.map { cell(it, 2) } + odd
    }

    // Up to five on an arc along the plate's lower edge, left to right.
    fun arc(count: Int): List<Spot> {
        val small = count - 1
        return listOf(Spot(left = 0.21f, top = 0.06f, size = 0.58f)) +
            List(small) { onCircle(DOWN + ((small - 1) / 2f - it) * ARC_STEP, ORBIT, size = 0.16f) }
    }

    // Up to eight round it, clockwise from the top.
    fun halo(count: Int): List<Spot> {
        val round = count - 1
        return listOf(middled(MIDDLE, MIDDLE, size = 0.46f)) +
            List(round) { onCircle(UP + it * CIRCLE / round, ORBIT, size = 0.15f) }
    }

    // The second on the first's bottom right corner, over it.
    fun badge(count: Int): List<Spot> =
        listOf(Spot(0f, 0f, BADGED), Spot(left = 0.58f, top = 0.58f, size = 0.42f)).take(count)

    const val BADGED = 0.86f

    private const val SIDE = 0.22f
    private const val SIDE_GAP = 0.04f
    private const val SIDE_LEFT = 0.64f

    private const val PADDING = 0.12f
    private const val CELL_GAP = 0.03f
    private const val CELL = (1f - 2 * PADDING - 2 * CELL_GAP) / 3

    private const val ORBIT = 0.385f
    private const val ARC_STEP = 33f
    private const val UP = -90f
    private const val DOWN = 90f
    private const val CIRCLE = 360f
}

// Nebula: those of a few apps in a row, a pile or a curl, as above.
internal object GroupLayout {

    // Two over up to three; two alone in the middle.
    fun twoOverThree(count: Int): List<Spot> =
        if (count == 2) {
            row(2, (1f - PAIR) / 2, PAIR, gap = 0.04f)
        } else {
            row(2, top = 0.15f, PAIR, gap = 0.04f) + row(count - 2, top = 0.57f, size = 0.25f, gap = 0.03f)
        }

    // The first in the middle, the second behind it at its right, the third
    // at its left.
    fun carousel(count: Int): List<Spot> {
        fun behind(x: Float) = middled(x, MIDDLE, size = 0.38f)
        return if (count == 2) {
            listOf(middled(x = 0.4f, MIDDLE, FRONT), behind(x = 0.67f))
        } else {
            listOf(middled(MIDDLE, MIDDLE, FRONT), behind(x = 0.77f), behind(x = 0.23f))
        }
    }

    // Dropped on the plate, each turned a little.
    fun pile(count: Int): List<Spot> = listOf(
        middled(x = 0.54f, y = 0.54f, DROPPED).copy(turn = -6f),
        middled(x = 0.34f, y = 0.39f, DROPPED).copy(turn = -20f),
        middled(x = 0.65f, y = 0.36f, DROPPED).copy(turn = 14f),
        middled(x = 0.4f, y = 0.68f, DROPPED).copy(turn = 26f)
    ).take(count).inTheMiddle()

    // Each smaller than the last, curling clockwise round the plate. Neither
    // round nor square icons touch. All five stand as they are.
    fun trail(count: Int): List<Spot> {
        val trail = listOf(
            middled(x = 0.3f, y = 0.385f, size = 0.46f),
            middled(x = 0.7f, y = 0.28f, size = 0.32f),
            middled(x = 0.825f, y = 0.57f, size = 0.26f),
            middled(x = 0.69f, y = 0.805f, size = 0.21f),
            middled(x = 0.5f, y = 0.88f, size = 0.16f)
        )
        return if (count >= trail.size) trail else trail.take(count).inTheMiddle()
    }

    private fun row(count: Int, top: Float, size: Float, gap: Float): List<Spot> {
        val width = count * size + (count - 1) * gap
        return List(count) { Spot((1f - width) / 2 + it * (size + gap), top, size) }
    }

    // Moved so that the box round them all, before they are turned, is in the
    // icon's middle.
    private fun List<Spot>.inTheMiddle(): List<Spot> {
        val x = (minOf { it.left } + maxOf { it.right }) / 2
        val y = (minOf { it.top } + maxOf { it.bottom }) / 2
        return map { it.copy(left = it.left + MIDDLE - x, top = it.top + MIDDLE - y) }
    }

    private const val PAIR = 0.38f
    private const val FRONT = 0.52f
    private const val DROPPED = 0.42f
}

// Nebula: Grid in a grid: the 2 x 2 grid's four cells, each with one app or,
// as the folder fills, a small 2 x 2 of up to four. They turn into small ones
// from the last cell back, so the first apps stay large the longest.
internal object NestedGridLayout {

    const val MOST = 16

    // How many apps each cell holds, top left, top right, bottom left, bottom
    // right; up to four apps have a cell each. Only the last can have room left.
    fun cells(count: Int): List<Int> {
        val shown = count.coerceIn(0, MOST)
        if (shown <= CELLS) return List(shown) { 1 }
        // Each cell that turns makes room for MORE; rounded up.
        val small = (shown - CELLS + MORE - 1) / MORE
        val large = CELLS - small
        val last = shown - large - (small - 1) * CELLS
        return List(large) { 1 } + List(small - 1) { CELLS } + last
    }

    // In reading order, in the cells and in a small grid. A small grid fills
    // its cell.
    fun spots(count: Int): List<Spot> = cells(count).flatMapIndexed { cell, apps ->
        val left = PADDING + cell % 2 * (CELL + GAP)
        val top = PADDING + cell / 2 * (CELL + GAP)
        if (apps == 1) {
            listOf(Spot(left, top, CELL))
        } else {
            List(apps) { Spot(left + it % 2 * (MINI + MINI_GAP), top + it / 2 * (MINI + MINI_GAP), MINI) }
        }
    }

    private const val CELLS = 4
    private const val MORE = 3

    // The Grid's own (FolderIconDrawable.drawGrid).
    private const val PADDING = 0.12f
    private const val GAP = 0.04f
    private const val CELL = (1f - 2 * PADDING - GAP) / 2

    private const val MINI_GAP = 0.03f
    private const val MINI = (CELL - MINI_GAP) / 2
}

private const val MIDDLE = 0.5f
private const val HALF_CIRCLE = 180

// A spot by its middle.
private fun middled(x: Float, y: Float, size: Float) = Spot(x - size / 2, y - size / 2, size)

// One on a circle round the icon's middle, clockwise from its right.
private fun onCircle(degrees: Float, radius: Float, size: Float): Spot {
    val angle = degrees * PI / HALF_CIRCLE
    return middled(MIDDLE + radius * cos(angle).toFloat(), MIDDLE + radius * sin(angle).toFloat(), size)
}
