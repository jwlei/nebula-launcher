package com.supernova.launcher.ui.settings

import kotlin.math.abs

// Nebula: a swipe up or down on a page's preview (PreviewPane), which folds
// or opens it (PreviewFold): one to a touch, told as soon as the finger has
// gone that far. slop: how far a finger moves before it is a swipe at all.
internal class PreviewSwipe(private val slop: Int) {
    enum class Way { UP, DOWN }

    private var downX = 0f
    private var downY = 0f

    // The touch has been a swipe, one way or another.
    private var spent = false

    // The finger has stayed where it went down: a tap, when it lifts.
    val still: Boolean get() = !spent

    fun down(x: Float, y: Float) {
        downX = x
        downY = y
        spent = false
    }

    // The swipe that reaching x, y makes of the touch; null for none, not
    // yet, or one sideways, which is for what the preview shows.
    fun moved(x: Float, y: Float): Way? {
        val across = abs(x - downX)
        val along = abs(y - downY)
        if (spent || maxOf(across, along) <= slop) return null
        spent = true
        return when {
            along <= across -> null
            y < downY -> Way.UP
            else -> Way.DOWN
        }
    }
}
