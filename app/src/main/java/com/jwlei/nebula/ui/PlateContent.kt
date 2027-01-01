package com.jwlei.nebula.ui

import kotlin.math.abs

// Nebula: where the house and words of the drawer's "Home screen" plate, or
// of the chip in its stead (HomeDropPlace), go. centre: the middle of the two together, across the plate.
// room: the most the words may take beside the house. aside: moved out of the
// middle, beside a cutout.
internal data class PlateContent(val centre: Float, val room: Float, val aside: Boolean) {

    // The plate, or a camera's cutout, in the same coordinates.
    data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        fun meets(other: Box) =
            left < other.right && other.left < right && top < other.bottom && other.top < bottom
    }

    // house: the house, and a padlock if there is one, and the gaps to the words. inset: kept free at the
    // plate's round ends. asideInset: the same beside a cutout, where room is
    // short. margin: kept free beside a cutout.
    data class Sizes(val house: Float, val inset: Float, val asideInset: Float, val margin: Float)

    // A stretch across the plate.
    private data class Span(val from: Float, val to: Float) {
        val wide get() = to - from
    }

    companion object {
        // The middle of the plate, or of its wider free side where a cutout
        // lies on it. With no room for the house on either side, the middle
        // after all.
        fun place(plate: Box, cutouts: List<Box>, sizes: Sizes, rtl: Boolean): PlateContent {
            val ends = Span(plate.left + sizes.asideInset, plate.right - sizes.asideInset)
            val side = beside(ends, cutouts.filter(plate::meets), sizes.margin, rtl)
                ?.takeIf { it.wide >= sizes.house }
            val span = side ?: Span(plate.left + sizes.inset, plate.right - sizes.inset)
            val room = (span.wide - sizes.house).coerceAtLeast(0f)
            return PlateContent((span.from + span.to) / 2, room, aside = side != null)
        }

        // The largest text size, from full down to least, at which the words
        // fit the room; least where none does, for them to be cut there.
        // widthAt: the words' width at a size.
        fun textSize(room: Float, full: Float, least: Float, widthAt: (Float) -> Float): Float =
            generateSequence(full) { it - SIZE_STEP }
                .takeWhile { it > least }
                .firstOrNull { widthAt(it) <= room }
                ?: least

        private const val SIZE_STEP = 0.5f

        // The wider side of the cutouts; null with none. Sides less than a
        // margin apart count as even, since a centred camera is seldom so to
        // the pixel: then the side reading starts from.
        private fun beside(ends: Span, cutouts: List<Box>, margin: Float, rtl: Boolean): Span? {
            if (cutouts.isEmpty()) return null
            val left = Span(ends.from, cutouts.minOf { it.left } - margin)
            val right = Span(cutouts.maxOf { it.right } + margin, ends.to)
            val onRight = if (abs(left.wide - right.wide) < margin) rtl else right.wide > left.wide
            return if (onRight) right else left
        }
    }
}
