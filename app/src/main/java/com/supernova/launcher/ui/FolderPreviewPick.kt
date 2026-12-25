package com.supernova.launcher.ui

// Which members a folder's preview draws, in the order it draws them. The
// tiled styles (2 x 2, 3 x 3) are a miniature of the open folder: its
// top-left corner, read row by row as the window is, so an app sits in the
// preview where it sits in the window; Auto grid is the one its number of
// apps asks for (autoGrid). Every other style, and a first app drawn large,
// takes the window's first apps in its reading order.
object FolderPreviewPick {

    fun <T> shown(
        members: List<T>,
        windowColumns: Int,
        style: FolderPreviewStyle,
        prioritizeFirst: Boolean,
        limit: Int
    ): List<T> {
        // A first app drawn large shows it and the next three, no more: it
        // used to ask for nine icons and draw four (#289).
        val grid = if (style == FolderPreviewStyle.GRID_AUTO) autoGrid(members.size) else style
        val side = when {
            prioritizeFirst -> 0
            grid == FolderPreviewStyle.GRID -> GRID_SIDE
            grid == FolderPreviewStyle.GRID_3X3 -> GRID_3X3_SIDE
            else -> 0
        }
        // A window no wider than the tile, or a folder the tile holds whole,
        // reads straight into it.
        if (side == 0 || windowColumns <= side || members.size <= side * side) {
            return members.take(if (prioritizeFirst) PRIORITIZED else mostOf(style) ?: limit)
        }
        val corner = members.filterIndexed { index, _ ->
            index % windowColumns < side && index / windowColumns < side
        }
        // The corner of a wide window with one or two rows can hold no more
        // than a 2 x 2: Auto grid would be drawn as one, for a folder of ten.
        val short = style == FolderPreviewStyle.GRID_AUTO && autoGrid(corner.size) != grid
        return if (short) members.take(limit) else corner
    }

    // Nebula: Auto grid's own: 2 x 2 up to four apps, 3 x 3 from five
    // (upstream #617). Asked with a folder's apps and again, by the drawable,
    // with those shown gives the same.
    fun autoGrid(count: Int): FolderPreviewStyle =
        if (count <= GRID_SIDE * GRID_SIDE) FolderPreviewStyle.GRID else FolderPreviewStyle.GRID_3X3

    // All that a style draws where that is fewer than are asked for, so no
    // icon is rendered for nothing; null for the limit.
    private fun mostOf(style: FolderPreviewStyle): Int? = when (style) {
        FolderPreviewStyle.FIRST_IN_FRONT -> IN_FRONT
        FolderPreviewStyle.FIRST_ABOVE -> ABOVE
        FolderPreviewStyle.RING_FIVE -> RING
        else -> null
    }

    // Whether the first app takes half the icon's width or more. On a Large
    // folder, twice the size, that is over a whole icon's, so it draws the
    // app's Large copy to stay sharp.
    fun firstIsBig(style: FolderPreviewStyle, prioritizeFirst: Boolean): Boolean = prioritizeFirst || when (style) {
        FolderPreviewStyle.STACK, FolderPreviewStyle.FAN, FolderPreviewStyle.LINE,
        FolderPreviewStyle.FIRST_IN_FRONT, FolderPreviewStyle.FIRST_ABOVE -> true
        else -> false
    }

    private const val PRIORITIZED = 4
    private const val IN_FRONT = 2
    private const val ABOVE = 3
    private const val RING = 5
    private const val GRID_SIDE = 2
    private const val GRID_3X3_SIDE = 3
}
