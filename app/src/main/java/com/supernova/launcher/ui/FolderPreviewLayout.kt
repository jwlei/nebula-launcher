package com.supernova.launcher.ui

// Nebula: where a folder preview's members stand in the styles that show the
// first app larger than the rest, as shares of the icon's side. The first
// spot is the first app's and lies on top; FolderIconDrawable draws them.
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

    private fun centred(size: Float, top: Float) = Spot((1f - size) / 2, top, size)

    private const val FRONT = 0.84f
    private const val BEHIND = 0.64f

    // Sized so round icons stay clear of a round plate's edge.
    private const val LARGE = 0.52f
    private const val LARGE_TOP = 0.07f
    private const val SMALL = 0.28f
    private const val GAP = 0.04f
    private const val ALONE = 0.62f
}
