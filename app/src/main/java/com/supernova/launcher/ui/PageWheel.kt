package com.supernova.launcher.ui

import android.view.View
import kotlin.math.max
import kotlin.math.tan

// Nebula: the Wheel page effect. The pages sit on a large wheel that turns
// below the screen: each holds its place but for a turn about the wheel's
// middle, TURN degrees from one page to the next, neither shrinking nor
// fading.
internal object PageWheel {

    private const val TURN = 21f

    // The wheel's middle under the page's foot, in page heights.
    private const val DEPTH = 1.2f

    // Turned right about that middle for a page waiting at the right.
    fun turn(position: Float): Float = TURN * position

    // How far under the page's foot the middle is. Never so near that a page
    // a whole turn away still has a corner in view: a page a page away is
    // hidden, and what was left of it would go at once.
    fun depth(width: Float, height: Float): Float {
        val clear = width / 2f / tan(Math.toRadians(TURN / 2.0)).toFloat()
        return max(DEPTH * height, clear)
    }

    fun apply(page: View, position: Float) {
        if (position == 0f || page.width == 0) {
            page.translationX = 0f
            page.rotation = 0f
            page.resetPivot()
            return
        }
        // The next page waits at the left in a right-to-left layout.
        val side = PageTransformers.side(page)
        page.translationX = -position * page.width * side
        page.pivotX = page.width / 2f
        page.pivotY = page.height + depth(page.width.toFloat(), page.height.toFloat())
        page.rotation = turn(position) * side
    }
}
