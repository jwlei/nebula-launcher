package com.jwlei.nebula.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import androidx.core.view.children
import com.google.android.material.tabs.TabLayout
import com.jwlei.nebula.R

// Nebula: the drawer's tab bar, which with DrawerTabFit.ROWS puts the tabs that
// don't fit in more rows (TabRows) instead of scrolling sideways. The tabs are
// TabLayout's own and measured by it; only their places are ours. Its
// indicator slides along one row and is as tall as the bar, so in several
// rows it is hidden and the selected tab wears the same mark itself.
class DrawerTabs @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : TabLayout(context, attrs) {

    var fit = DrawerTabFit.SWIPE
        set(value) {
            if (field != value) requestLayout()
            field = value
        }

    // The tabs' places while they take more than one row, else null.
    internal var rows: TabRows? = null
        private set

    private val strip: ViewGroup get() = getChildAt(0) as ViewGroup
    internal val widths: List<Int> get() = strip.children.map { it.measuredWidth }.toList()

    private var style = DrawerTabStyle.CLASSIC
    private var markColor = 0
    private var ownMarks: List<Drawable> = emptyList()

    // Whether the mark slides to a tab picked, else it is there at once.
    var slides: () -> Boolean = { true }

    override fun selectTab(tab: Tab?, updateIndicator: Boolean) {
        super.selectTab(tab, updateIndicator)
        val stays = tab == null || !updateIndicator || slides()
        if (!stays) setScrollPosition(selectedTabPosition, 0f, true)
    }

    // The bar's colours: its labels and icons in text, those not selected
    // dimmer, and the selected one's mark in the accent, or none where the
    // label is the mark. Returns the mark's colour.
    fun dress(style: DrawerTabStyle, text: Int, accent: Int): Int {
        val dim = ColorUtils.setAlphaComponent(text, DIM_ALPHA)
        val selected = if (style == DrawerTabStyle.TEXT) accent else text
        setTabTextColors(dim, selected)
        tabIconTint = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_selected), intArrayOf()), intArrayOf(selected, dim)
        )
        val density = resources.displayMetrics.density
        this.style = style
        markColor = if (style == DrawerTabStyle.BUBBLE) ColorUtils.setAlphaComponent(accent, BUBBLE_ALPHA) else accent
        when (style) {
            DrawerTabStyle.CLASSIC, DrawerTabStyle.LINE_ABOVE ->
                setSelectedTabIndicator(R.drawable.tab_indicator_drawer)
            DrawerTabStyle.BUBBLE -> setSelectedTabIndicator(TabPill.shape(density))
            DrawerTabStyle.OUTLINE -> setSelectedTabIndicator(TabPill.outline(density))
            DrawerTabStyle.DOT -> setSelectedTabIndicator(TabDot.Indicator(density))
            DrawerTabStyle.TEXT -> setSelectedTabIndicator(null)
        }
        setSelectedTabIndicatorGravity(
            when (style) {
                DrawerTabStyle.BUBBLE, DrawerTabStyle.OUTLINE -> INDICATOR_GRAVITY_STRETCH
                DrawerTabStyle.LINE_ABOVE -> INDICATOR_GRAVITY_TOP
                else -> INDICATOR_GRAVITY_BOTTOM
            }
        )
        // A line is as long as the label, the rest have the whole tab.
        isTabIndicatorFullWidth = style != DrawerTabStyle.CLASSIC && style != DrawerTabStyle.LINE_ABOVE
        setSelectedTabIndicatorColor(markColor)
        showMarks()
        return markColor
    }

    // Each tab's background, once the bar has its tabs and its mark: what a
    // press fills, and in rows the mark.
    fun press(color: Int) {
        val inRows = fit == DrawerTabFit.ROWS
        ownMarks = strip.children.mapNotNull { tab ->
            val mark = if (inRows) ownMark()?.let(TabPill::whenSelected) else null
            TabPill.press(tab, color, mark)
            mark
        }.toList()
        showMarks()
    }

    private fun ownMark(): Drawable? {
        val density = resources.displayMetrics.density
        val mark = when (style) {
            DrawerTabStyle.CLASSIC -> TabPill.line(density, Gravity.BOTTOM)
            DrawerTabStyle.LINE_ABOVE -> TabPill.line(density, Gravity.TOP)
            DrawerTabStyle.BUBBLE -> TabPill.shape(density)
            DrawerTabStyle.OUTLINE -> TabPill.outline(density)
            DrawerTabStyle.DOT -> TabDot.under(density)
            DrawerTabStyle.TEXT -> null
        }
        return mark?.apply { setTint(markColor) }
    }

    // Never by a setter of TabLayout's: they ask for a layout, and this is
    // decided in one.
    private fun showMarks() {
        val own = rows != null
        tabSelectedIndicator?.alpha = if (own) 0 else OPAQUE
        ownMarks.forEach { it.alpha = if (own) OPAQUE else 0 }
        strip.invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val room = MeasureSpec.getSize(widthMeasureSpec)
        val bounded = MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED
        // In several rows a row is lower than the bar of one, so two of them
        // take little more room than it did.
        val rowHeight = minOf(measuredHeight, (ROW_DP * resources.displayMetrics.density).toInt())
        val placed = if (fit == DrawerTabFit.ROWS && bounded) rowsIn(room, rowHeight) else null
        val count = placed?.rows(widths)?.size ?: 1
        val was = rows
        rows = placed?.takeIf { count > 1 }
        if (rows != null) {
            val height = MeasureSpec.makeMeasureSpec(rowHeight, MeasureSpec.EXACTLY)
            strip.children.forEach { tab ->
                tab.measure(MeasureSpec.makeMeasureSpec(tab.measuredWidth, MeasureSpec.EXACTLY), height)
            }
            setMeasuredDimension(room, rowHeight * count)
        }
        if ((was == null) != (rows == null)) showMarks()
    }

    // A bar is measured many times at one size: the same rows serve them all.
    private var measured: TabRows? = null

    private fun rowsIn(room: Int, rowHeight: Int): TabRows {
        val centered = tabGravity == GRAVITY_CENTER
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        return measured?.takeIf { it.isFor(room, rowHeight, centered, rtl) }
            ?: TabRows(room, rowHeight, centered, rtl).also { measured = it }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        val spots = rows?.place(widths) ?: return
        strip.layout(0, 0, width, height)
        strip.children.forEachIndexed { i, tab ->
            val (left, top) = spots[i]
            tab.layout(left, top, left + tab.measuredWidth, top + tab.measuredHeight)
        }
        scrollTo(0, 0)
    }

    // A held tab (TabReorder) this far from where it is laid out, kept on the
    // bar, and the place among the movable ones that is nearest.
    internal fun carry(held: View, dx: Float, dy: Float, movable: List<View>, from: Int): TabRows.Move? {
        val x = (held.left + dx).coerceIn(0f, (width - held.width).coerceAtLeast(0).toFloat())
        val y = (held.top + dy).coerceIn(0f, (height - held.height).coerceAtLeast(0).toFloat())
        held.translationX = x - held.left
        held.translationY = y - held.top
        return rows?.moveTo(widths, movable.map(strip::indexOfChild), from, x + held.width / 2f, y + held.height / 2f)
    }

    internal fun makeRoom(move: TabRows.Move, held: View, durationMs: Long) {
        strip.children.forEachIndexed { i, tab ->
            if (tab === held) return@forEachIndexed
            val (left, top) = move.spots[i]
            tab.animate().translationX((left - tab.left).toFloat()).translationY((top - tab.top).toFloat())
                .setDuration(durationMs).setInterpolator(Motion.MOVE).start()
        }
    }

    private companion object {
        const val BUBBLE_ALPHA = 0x3D
        const val DIM_ALPHA = 0xB3
        const val OPAQUE = 255
        // A row of several: the pill (TabPill, 24 dp) and 2 dp over and under
        // it, so the pills of two rows are 4 dp apart.
        const val ROW_DP = 28
    }
}
