package com.supernova.launcher.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import androidx.core.graphics.ColorUtils

// Nebula: the pill of the drawer's tabs: what the Bubble tab type draws behind
// the selected one, and what a press on any of them fills, rather than the
// whole of the bar's height round it.
object TabPill {

    private const val RADIUS_DP = 100f
    private const val INSET_DP = 6f
    private const val PRESS_ALPHA = 0x1F

    // Fully round, a little inside the bar's height at top and bottom. White,
    // for the bar to tint.
    fun shape(density: Float): Drawable {
        val pill = GradientDrawable().apply {
            cornerRadius = RADIUS_DP * density
            setColor(Color.WHITE)
        }
        val inset = (INSET_DP * density).toInt()
        return InsetDrawable(pill, 0, inset, 0, inset)
    }

    // A tab's press, or that of the button beside the tabs, in their colour.
    fun press(view: View, color: Int) {
        // A background brings its inset along as the view's padding.
        val sides = view.paddingStart to view.paddingEnd
        val ends = view.paddingTop to view.paddingBottom
        view.background = RippleDrawable(
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, PRESS_ALPHA)),
            null,
            shape(view.resources.displayMetrics.density)
        )
        view.setPaddingRelative(sides.first, ends.first, sides.second, ends.second)
    }
}
