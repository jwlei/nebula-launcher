package com.supernova.launcher.ui

import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import kotlin.math.roundToInt

// Nebula: the short line that marks the tab showing, under the middle of its
// name: of Settings' two titles (SettingsTabTitles), and of the drawer's tabs
// with the Tab type Line (DrawerTabs). As thick and as round as the bar of the
// drawer's Classic tabs (tab_indicator_drawer), and as long all the way from
// one tab to another.
internal object TabLine {

    const val HEIGHT_DP = 3f
    const val WIDTH_DP = 24f

    // White, for its owner to tint, and with a size of its own, by which a
    // TabLayout knows how tall to draw it.
    fun shape(density: Float): Drawable = GradientDrawable().apply {
        setSize((WIDTH_DP * density).roundToInt(), (HEIGHT_DP * density).roundToInt())
        cornerRadius = HEIGHT_DP * density
        setColor(Color.WHITE)
    }

    // Where it is with its middle at x and its top at y.
    fun at(x: Float, y: Int, density: Float): Rect {
        val left = (x - WIDTH_DP * density / 2).roundToInt()
        return Rect(left, y, left + (WIDTH_DP * density).roundToInt(), y + (HEIGHT_DP * density).roundToInt())
    }

    // As one tab's own background, for the bar in several rows: at its foot.
    fun under(density: Float): Drawable = LayerDrawable(arrayOf(shape(density))).apply {
        setLayerGravity(0, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        setLayerSize(0, (WIDTH_DP * density).roundToInt(), (HEIGHT_DP * density).roundToInt())
    }

    // As the selected-tab indicator of a TabLayout, whose bounds go from the one
    // tab's to the other's, under a finger and after a tap: the line stays in
    // the middle of them.
    class Indicator(private val density: Float) : DrawableWrapper(shape(density)) {
        override fun onBoundsChange(bounds: Rect) {
            drawable?.bounds = at(bounds.exactCenterX(), bounds.top, density)
        }
    }
}
