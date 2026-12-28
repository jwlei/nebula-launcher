package com.supernova.launcher.ui

import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable

// Nebula: the short line that marks the tab showing, under the middle of its
// name: of Settings' two titles (SettingsTabTitles). As thick and as round as
// the bar of the drawer's Classic tabs (tab_indicator_drawer). On the way to
// another tab it first reaches over to it and then lets go of the one it was
// under.
internal object TabLine {

    const val HEIGHT_DP = 3f
    const val WIDTH_DP = 24f

    // White, for its owner to tint.
    fun shape(density: Float): Drawable = GradientDrawable().apply {
        cornerRadius = HEIGHT_DP * density
        setColor(Color.WHITE)
    }

    // Its left and right end, width long under a tab. from and to: the middles
    // of the two tabs; at: how far it is from the one to the other, 0 to 1.
    fun ends(from: Float, to: Float, at: Float, width: Float): Pair<Float, Float> {
        fun middle(at: Float) = from + (to - from) * at.coerceIn(0f, 1f)
        val head = middle(2 * at)
        val tail = middle(2 * at - 1)
        return minOf(head, tail) - width / 2 to maxOf(head, tail) + width / 2
    }
}
