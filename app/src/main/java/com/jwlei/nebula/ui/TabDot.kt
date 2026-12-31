package com.jwlei.nebula.ui

import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import kotlin.math.roundToInt

// Nebula: the dot that marks the drawer's selected tab (DrawerTabStyle.DOT),
// under the middle of its label, and as round all the way from one tab to
// another.
internal object TabDot {

    const val SIZE_DP = 6f

    private fun px(density: Float): Int = (SIZE_DP * density).roundToInt()

    // White, for the bar to tint, and with a size of its own, by which a
    // TabLayout knows how tall to draw it.
    private fun shape(density: Float): Drawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setSize(px(density), px(density))
        setColor(Color.WHITE)
    }

    // Where it is with its middle at x and its top at y.
    fun at(x: Float, y: Int, density: Float): Rect {
        val left = (x - px(density) / 2f).roundToInt()
        return Rect(left, y, left + px(density), y + px(density))
    }

    // As one tab's own background, for the bar in several rows: at its foot.
    fun under(density: Float): Drawable = LayerDrawable(arrayOf(shape(density))).apply {
        setLayerGravity(0, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        setLayerSize(0, px(density), px(density))
    }

    // As the selected-tab indicator of a TabLayout, whose bounds go from the one
    // tab's to the other's, under a finger and after a tap: the dot stays in
    // the middle of them.
    class Indicator(private val density: Float) : DrawableWrapper(shape(density)) {
        override fun onBoundsChange(bounds: Rect) {
            drawable?.bounds = at(bounds.exactCenterX(), bounds.top, density)
        }
    }
}
