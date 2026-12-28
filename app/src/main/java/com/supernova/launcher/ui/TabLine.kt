package com.supernova.launcher.ui

import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import com.google.android.material.tabs.TabLayout
import kotlin.math.roundToInt

// Nebula: the short line that marks the tab showing, under the middle of its
// name: of Settings' two titles (SettingsTabTitles), and of the drawer's tabs
// with the Tab type Line (DrawerTabs). As thick and as round as
// the bar of the drawer's Classic tabs (tab_indicator_drawer). On the way to
// another tab it first reaches over to it and then lets go of the one it was
// under.
internal object TabLine {

    const val HEIGHT_DP = 3f
    const val WIDTH_DP = 24f

    // White, for its owner to tint, and with a size of its own, by which a
    // TabLayout knows how tall to draw it.
    fun shape(density: Float): Drawable = GradientDrawable().apply {
        setSize((WIDTH_DP * density).toInt(), (HEIGHT_DP * density).toInt())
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

    // The ends with the line's middle at a point of a bar of tabs, whose
    // middles are given: on its way from the tab it last stood under to the
    // one selected, past any between them, or under a finger between two
    // neighbours.
    fun endsAt(point: Float, middles: List<Float>, stood: Int, selected: Int, width: Float): Pair<Float, Float> {
        val (from, to) = way(point, middles, stood, selected) ?: return point - width / 2 to point + width / 2
        return ends(from, to, (point - from) / (to - from), width)
    }

    private fun way(point: Float, middles: List<Float>, stood: Int, selected: Int): Pair<Float, Float>? {
        val neighbours = middles.sorted().zipWithNext()
        val picked = middles.getOrNull(stood)?.let { from -> middles.getOrNull(selected)?.let { from to it } }
        return (listOfNotNull(picked) + neighbours).firstOrNull { (from, to) ->
            from != to && point in minOf(from, to)..maxOf(from, to)
        }
    }

    // As one tab's own background, for the bar in several rows: at its foot.
    fun under(density: Float): Drawable = LayerDrawable(arrayOf(shape(density))).apply {
        setLayerGravity(0, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        setLayerSize(0, (WIDTH_DP * density).toInt(), (HEIGHT_DP * density).toInt())
    }

    // As the selected-tab indicator of a TabLayout, which moves it evenly from
    // one tab's middle to another's, under a finger and after a tap: the line
    // is drawn where that place has it, out of the indicator's own bounds
    // while it reaches over.
    class Indicator(private val tabs: TabLayout) : DrawableWrapper(shape(tabs.resources.displayMetrics.density)) {
        private val width = WIDTH_DP * tabs.resources.displayMetrics.density
        private var stood = -1

        override fun onBoundsChange(bounds: Rect) {
            val middles = List(tabs.tabCount) { i -> tabs.getTabAt(i)?.view?.run { (left + right) / 2f } ?: 0f }
            val point = bounds.exactCenterX()
            val selected = tabs.selectedTabPosition
            if (middles.getOrNull(selected) == point) stood = selected
            val (left, right) = endsAt(point, middles, stood, selected, width)
            drawable?.setBounds(left.roundToInt(), bounds.top, right.roundToInt(), bounds.bottom)
        }
    }
}
