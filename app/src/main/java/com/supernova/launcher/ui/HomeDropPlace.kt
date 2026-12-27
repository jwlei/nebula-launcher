package com.supernova.launcher.ui

import com.supernova.launcher.ui.PlateContent.Box

// Nebula: what stands for the way home while an icon is held in the drawer
// (HomeDropMark), and where. A plate, where the drawer keeps a strip clear
// (the status bar's and the camera's room, and the drawer's own padding):
// above a search bar or tabs at the top, or else above the list's first row.
// Where neither is high enough for one, a thin bar along the list's top with
// a chip on it. Nothing here moves the drawer: both are fitted to it. All in
// px, in one view's coordinates.
internal sealed interface HomeDropPlace {

    // The top of the free strip. Nothing is drawn above it.
    val top: Float

    // The lower edge of where a hold counts.
    val lower: Float

    // house: its side. text: the words' size, in sp.
    data class Plate(override val top: Float, val box: Box, val radius: Float, val house: Float, val text: Float) :
        HomeDropPlace {
        override val lower get() = box.bottom
    }

    // line: the bar, in the pieces cutouts leave of it. band: where the
    // chip may be, as high as the chip; it is also what counts.
    data class EdgeBar(override val top: Float, val line: List<Box>, val band: Box) : HomeDropPlace {
        override val lower get() = band.bottom
    }

    companion object {
        // above: from the drawer's top to the first thing in it, a search
        // bar, tabs or the list. list: from the list's top to its first row's
        // at rest. dp: px to a dp.
        fun of(above: Box, list: Box, cutouts: List<Box>, dp: Float): HomeDropPlace =
            listOf(above, list).firstOrNull { it.bottom - it.top >= LEAST_STRIP * dp }?.let { plate(it, dp) }
                ?: edgeBar(list, cutouts, dp)

        private fun plate(strip: Box, dp: Float): Plate {
            val box = Box(
                left = strip.left + PLATE_SIDE * dp,
                top = strip.top + GAP * dp,
                right = strip.right - PLATE_SIDE * dp,
                bottom = strip.bottom - GAP * dp
            )
            val height = (box.bottom - box.top) / dp
            return Plate(
                top = strip.top,
                box = box,
                radius = minOf(height / 2, MOST_RADIUS) * dp,
                // The house keeps within the lowest plates' edge.
                house = grown(height, HOUSE, HOUSE_GROWS).coerceIn(0f, minOf(MOST_HOUSE, height - 2)) * dp,
                text = grown(height, TEXT, TEXT_GROWS).coerceIn(TEXT, MOST_TEXT)
            )
        }

        // At a height, what is `at` on a plate of LOW dp and gains by a share
        // of what the plate is higher.
        private fun grown(height: Float, at: Float, by: Float) = at + (height - LOW) * by

        private fun edgeBar(list: Box, cutouts: List<Box>, dp: Float): EdgeBar {
            val left = list.left + BAR_SIDE * dp
            val right = list.right - BAR_SIDE * dp
            val line = Box(left, list.top + CASING * dp, right, list.top + (CASING + BAR) * dp)
            val band = Box(left, list.top, right, list.top + CHIP * dp)
            return EdgeBar(list.top, broken(line, cutouts.filter(line::meets), BAR_MARGIN * dp), band)
        }

        // The line without the cutouts and a margin either side of each.
        private fun broken(line: Box, cutouts: List<Box>, margin: Float): List<Box> =
            cutouts.fold(listOf(line)) { pieces, cutout ->
                pieces.flatMap { piece ->
                    listOf(
                        piece.copy(right = minOf(piece.right, cutout.left - margin)),
                        piece.copy(left = maxOf(piece.left, cutout.right + margin))
                    )
                }.filter { it.right > it.left }
            }

        // How far a fill has spread from one box to the ends of another; to
        // both at once, however far each is.
        fun spread(from: Box, whole: Box, filled: Float): Box = whole.copy(
            left = from.left - (from.left - whole.left) * filled,
            right = from.right + (whole.right - from.right) * filled
        )

        // No status bar is lower, so one always has room for a plate; on a
        // lower strip the words, at their least size, would not fit it.
        private const val LEAST_STRIP = 24f
        private const val GAP = 4f
        private const val PLATE_SIDE = 12f
        private const val MOST_RADIUS = 16f

        // On the plate of a 28dp status bar, 20dp high; and what each gains
        // for a dp more, for 22 and 15 on the 32dp plate of a 40dp cutout.
        private const val LOW = 20f
        private const val HOUSE = 18f
        private const val HOUSE_GROWS = 1f / 3
        private const val MOST_HOUSE = 28f
        private const val TEXT = 13f
        private const val TEXT_GROWS = 1f / 6
        private const val MOST_TEXT = 17f

        const val CASING = 1f
        private const val BAR = 3f
        private const val BAR_SIDE = 24f
        private const val BAR_MARGIN = 6f
        private const val CHIP = 24f
    }
}
