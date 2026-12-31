package com.jwlei.nebula.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

// Nebula: the pill of the drawer's tabs: what Bubble draws behind
// the selected one, and what a press on any of them fills, rather than the
// whole of the bar's height round it.
object TabPill {

    private const val RADIUS_DP = 100f
    private const val INSET_DP = 6f
    // The pill in a tab too low for that inset: never lower than this.
    private const val PILL_DP = 24f
    private const val OUTLINE_DP = 1.5f
    // tabPaddingStart and tabPaddingEnd.
    private const val BAR_SIDE_DP = 12f
    private const val PRESS_ALPHA = 0x1F

    // Fully round, a little inside the bar's height at top and bottom. White,
    // for the bar to tint.
    fun shape(density: Float): Drawable {
        val pill = GradientDrawable().apply {
            cornerRadius = RADIUS_DP * density
            setColor(Color.WHITE)
        }
        return Inside(pill, density)
    }

    // How far inside its tab's height the pill is, at top and at bottom: less
    // in a low tab (a row of several, DrawerTabs), so the pill stays as tall as
    // in the bar of one row and what shrinks is the room between the rows.
    internal fun inset(height: Int, density: Float): Int {
        val full = (INSET_DP * density).toInt()
        val spare = (height - (PILL_DP * density).toInt()) / 2
        return spare.coerceIn(0, full)
    }

    private class Inside(pill: Drawable, private val density: Float) : DrawableWrapper(pill) {
        override fun onBoundsChange(bounds: Rect) {
            val inset = inset(bounds.height(), density)
            drawable?.setBounds(bounds.left, bounds.top + inset, bounds.right, bounds.bottom - inset)
        }
    }

    // The pill's edge alone, what Outline draws round the selected tab. The
    // clear fill is set because a tinted shape with none is filled solid.
    fun outline(density: Float): Drawable {
        val ring = GradientDrawable().apply {
            cornerRadius = RADIUS_DP * density
            setColor(Color.TRANSPARENT)
            setStroke((OUTLINE_DP * density).roundToInt(), Color.WHITE)
        }
        return Inside(ring, density)
    }

    // The line at the selected tab (tab_indicator_drawer) as a tab's own
    // background: at its foot or its top (gravity), as wide as what is between
    // its paddings.
    fun line(density: Float, gravity: Int): Drawable {
        val side = (BAR_SIDE_DP * density).toInt()
        return LayerDrawable(arrayOf(TabLine.shape(density))).apply {
            setLayerGravity(0, gravity or Gravity.FILL_HORIZONTAL)
            setLayerHeight(0, (TabLine.HEIGHT_DP * density).toInt())
            setLayerInset(0, side, 0, side, 0)
        }
    }

    fun whenSelected(mark: Drawable): Drawable =
        StateListDrawable().apply { addState(intArrayOf(android.R.attr.state_selected), mark) }

    // A tab's press, or that of the button beside the tabs, in their colour;
    // over the tab's own mark, if it wears one (DrawerTabs).
    fun press(view: View, color: Int, mark: Drawable? = null) {
        // A background brings its inset along as the view's padding.
        val sides = view.paddingStart to view.paddingEnd
        val ends = view.paddingTop to view.paddingBottom
        view.background = RippleDrawable(
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, PRESS_ALPHA)),
            mark,
            shape(view.resources.displayMetrics.density)
        )
        view.setPaddingRelative(sides.first, ends.first, sides.second, ends.second)
    }
}
