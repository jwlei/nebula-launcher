package com.jwlei.nebula.ui

import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import kotlin.math.roundToInt

// Nebula: the short line that marks the tab showing, under the middle of its
// name: of Settings' two titles (SettingsTabTitles). As thick and as round as the
// line under the drawer's selected tab (tab_indicator_drawer), and as long all
// the way from one tab to another.
internal object TabLine {

    const val HEIGHT_DP = 3f
    const val WIDTH_DP = 24f

    // White, for its owner to tint, and with a size of its own.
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
}
