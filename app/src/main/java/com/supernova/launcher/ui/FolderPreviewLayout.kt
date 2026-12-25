package com.supernova.launcher.ui

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Nebula: where a folder preview's members stand in the styles Nebula added,
// as shares of the icon's side. The first spot is the first app's;
// FolderIconApps hands them to what draws and fits them.
object FolderPreviewLayout {

    // turn: degrees clockwise, about the spot's own middle.
    data class Spot(val left: Float, val top: Float, val size: Float, val turn: Float = 0f) {
        val right: Float get() = left + size
        val bottom: Float get() = top + size
    }

    // One style: the most apps it draws, how large one app alone is, in the
    // middle (null: spots says), and where two or more stand.
    private class Style(
        val most: Int,
        val alone: Float? = ALONE,
        val lastOnTop: Boolean = false,
        val spots: (Int) -> List<Spot>
    )

    private val styles = mapOf(
        FolderPreviewStyle.FIRST_IN_FRONT to Style(most = 2, alone = null, spots = ::firstInFront),
        FolderPreviewStyle.FIRST_ABOVE to Style(most = 3, alone = null, spots = ::firstAbove),
        FolderPreviewStyle.RING_FIVE to Style(most = RING_MOST, alone = null, spots = ::ringOfFive),
        FolderPreviewStyle.FIRST_BESIDE to Style(most = 4, spots = FirstLargeLayout::beside),
        FolderPreviewStyle.FIRST_CORNER to Style(most = 6, spots = FirstLargeLayout::corner),
        FolderPreviewStyle.FIRST_ARC to Style(most = 6, spots = FirstLargeLayout::arc),
        FolderPreviewStyle.HALO to Style(most = 9, spots = FirstLargeLayout::halo),
        FolderPreviewStyle.FIRST_BADGE to
            Style(most = 2, alone = FirstLargeLayout.BADGED, lastOnTop = true, spots = FirstLargeLayout::badge),
        FolderPreviewStyle.TWO_OVER_THREE to Style(most = 5, spots = GroupLayout::twoOverThree),
        FolderPreviewStyle.CAROUSEL to Style(most = 3, spots = GroupLayout::carousel),
        FolderPreviewStyle.PILE to Style(most = 4, spots = GroupLayout::pile),
        FolderPreviewStyle.TRAIL to Style(most = 5, spots = GroupLayout::trail),
        FolderPreviewStyle.GRID_NESTED to
            Style(most = NestedGridLayout.MOST, alone = null, spots = NestedGridLayout::spots)
    )

    // Where a style puts the first of count apps; none for a style that
    // FolderIconApps lays out itself.
    fun spots(style: FolderPreviewStyle, count: Int): List<Spot> {
        val laid = styles[style] ?: return emptyList()
        return when {
            count <= 0 -> emptyList()
            count == 1 && laid.alone != null -> listOf(centred(laid.alone, (1f - laid.alone) / 2))
            else -> laid.spots(count.coerceAtMost(laid.most))
        }
    }

    // The most apps a style laid out here draws, else null.
    fun mostOf(style: FolderPreviewStyle): Int? = styles[style]?.most

    // The order its spots are drawn in: the first app last, as it lies on
    // top, but for First with a badge.
    fun drawOrder(style: FolderPreviewStyle, shown: Int): IntProgression =
        if (styles[style]?.lastOnTop == true) 0 until shown else shown - 1 downTo 0

    // First in front: the first app nearly the icon's own size, the second
    // behind it, showing over its top right corner (upstream #691). One app
    // alone stands in the middle.
    fun firstInFront(count: Int): List<Spot> = when {
        count <= 0 -> emptyList()
        count == 1 -> listOf(centred(FRONT, (1f - FRONT) / 2))
        else -> listOf(Spot(0f, 1f - FRONT, FRONT), Spot(1f - BEHIND, 0f, BEHIND))
    }

    // First large, two below: the first app over the next two, side by side,
    // or over the one there is. One app alone is a little larger, in the middle.
    fun firstAbove(count: Int): List<Spot> {
        val large = centred(LARGE, LARGE_TOP)
        val row = LARGE_TOP + LARGE + GAP
        return when {
            count <= 0 -> emptyList()
            count == 1 -> listOf(centred(ALONE, (1f - ALONE) / 2))
            count == 2 -> listOf(large, centred(SMALL, row))
            else -> listOf(large, Spot((1f - GAP) / 2 - SMALL, row, SMALL), Spot((1f + GAP) / 2, row, SMALL))
        }
    }

    // Ring of five: up to five apps evenly round a ring, the middle empty,
    // clockwise from the top. Two stand side by side; one alone is larger, in
    // the middle.
    fun ringOfFive(count: Int): List<Spot> {
        val shown = count.coerceAtMost(RING_MOST)
        val start = if (shown == 2) PI else -PI / 2
        return when {
            count <= 0 -> emptyList()
            count == 1 -> listOf(centred(RING_ALONE, (1f - RING_ALONE) / 2))
            else -> List(shown) { index ->
                val angle = start + index * 2 * PI / shown
                val x = MIDDLE + RING_RADIUS * cos(angle).toFloat()
                val y = MIDDLE + RING_RADIUS * sin(angle).toFloat()
                Spot(x - RING_APP / 2, y - RING_APP / 2, RING_APP)
            }
        }
    }

    private fun centred(size: Float, top: Float) = Spot((1f - size) / 2, top, size)

    private const val FRONT = 0.84f
    private const val BEHIND = 0.64f

    // Sized so round icons stay clear of a round plate's edge.
    private const val LARGE = 0.52f
    private const val LARGE_TOP = 0.07f
    private const val SMALL = 0.28f
    private const val GAP = 0.04f
    private const val ALONE = 0.62f

    private const val MIDDLE = 0.5f
    private const val RING_MOST = 5
    private const val RING_RADIUS = 0.31f
    private const val RING_APP = 0.32f
    private const val RING_ALONE = 0.5f
}
