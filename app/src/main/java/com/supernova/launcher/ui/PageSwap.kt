package com.supernova.launcher.ui

import android.animation.TimeInterpolator

// Nebula: the Swap in place page effect. Nothing slides: this page's icons
// shrink away where they are over the first 55% of the swipe, and the next
// page's grow in their places from 45% on, in a wave from the edge the
// finger moves towards. A widget only fades, drawing back a little: shrunk to
// nothing, a large one looked heavy.
internal class PageSwap(
    private val leaving: TimeInterpolator,
    private val coming: TimeInterpolator
) : ItemEffect {

    // How much of an item shows, 0 to 1. column: where its middle stands.
    fun share(column: Float, columns: Int, position: Float): Float {
        val last = (columns - 1).coerceAtLeast(1)
        val wave = WAVE * (column / last).coerceIn(0f, 1f)
        return if (position <= 0f) {
            1f - leaving.getInterpolation(part(-position, wave))
        } else {
            coming.getInterpolation(part(1f - position, COMING + wave))
        }
    }

    private fun part(swipe: Float, from: Float): Float = ((swipe - from) / TURN).coerceIn(0f, 1f)

    override fun place(item: ItemPlace, position: Float, into: ItemSpot) {
        val share = share(item.column + (item.span - 1f) / 2f, item.columns, position)
        into.x = 0f
        into.scale = if (item.large) LARGE_SCALE + (1f - LARGE_SCALE) * share else share
        into.alpha = share
    }

    private companion object {
        // In parts of the swipe: an item's own turn, how much later the last
        // column's starts than the first's, and when the next page's begin.
        const val TURN = 0.4f
        const val WAVE = 0.15f
        const val COMING = 0.45f
        const val LARGE_SCALE = 0.9f
    }
}
