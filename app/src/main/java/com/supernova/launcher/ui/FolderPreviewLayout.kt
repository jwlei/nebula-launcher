package com.supernova.launcher.ui

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Nebula: where a folder preview's members stand in the styles Nebula added,
// as shares of the icon's side. The first spot is the first app's and lies on
// top; FolderIconDrawable draws them.
object FolderPreviewLayout {

    data class Spot(val left: Float, val top: Float, val size: Float) {
        val right: Float get() = left + size
        val bottom: Float get() = top + size
    }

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
