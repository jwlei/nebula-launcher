package com.supernova.launcher.ui.settings

import android.content.Context
import android.text.TextPaint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TabWidget
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.CollectionInfoCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.CollectionItemInfoCompat
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.ContrastRatio
import kotlin.math.abs
import kotlin.math.ceil

// Nebula: the Settings and Theme tabs as the large title over the two main
// lists (activity_settings): the names side by side, the one showing in the
// title's colour and the other dimmed. They scroll away with the list. A
// sideways swipe over the rows goes between them too (SettingsTabSwipe).
class SettingsTabTitles(context: Context, attrs: AttributeSet) : ViewGroup(context, attrs) {

    // A tab tapped, the one showing included, or swiped to: its place.
    var onPick: (Int) -> Unit = {}

    // The place of the tab whose page shows.
    var current = 0
        set(value) {
            field = value
            titles.forEachIndexed { place, title -> title.isSelected = place == value }
            follow(value.toFloat())
        }

    private lateinit var titles: List<TextView>
    private val gap = resources.getDimensionPixelSize(R.dimen.space_md)
    private val leastSize = resources.getDimension(R.dimen.text_headline)
    private val ink = context.getColor(R.color.settingsText)
    private var dimmed = ink

    // The first title as it stands at its full size, whose line both keep in
    // any size, so it is where a page's title would be in every language.
    private class Line(val size: Float, val height: Int, val baseline: Int)

    private var line: Line? = null
    private var pair = TitlePair(0f, 0)

    override fun onFinishInflate() {
        super.onFinishInflate()
        titles = List(childCount) { getChildAt(it) as TextView }
        titles.forEachIndexed { place, title ->
            title.setOnClickListener { onPick(place) }
            ViewCompat.setAccessibilityDelegate(title, TabRole(place))
        }
        current = 0
    }

    // The next tab's page slides in beside the one showing: at is how far
    // from the first tab to the second that is, and the colours go along.
    fun follow(at: Float) = titles.forEachIndexed { place, title ->
        title.setTextColor(ContrastRatio.mix(dimmed, ink, (1 - abs(at - place)).coerceIn(0f, 1f)))
    }

    // The page's colour, which the title of the other tab is dimmed toward.
    fun wear(@ColorInt page: Int) {
        dimmed = DimTitle.of(ink, page)
        follow(current.toFloat())
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val room = (width - paddingLeft - paddingRight).coerceAtLeast(0)
        val inRoom = MeasureSpec.makeMeasureSpec(room, MeasureSpec.AT_MOST)
        val anyHeight = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        val full = line ?: titles.first().let { first ->
            first.measure(anyHeight, anyHeight)
            Line(first.textSize, first.measuredHeight, first.baseline).also { line = it }
        }
        pair = TitlePair.of(room, gap, full.size, leastSize) { size -> titles.map { widthOf(it, size) } }
        for (title in titles) {
            if (title.textSize != pair.size) title.setTextSize(TypedValue.COMPLEX_UNIT_PX, pair.size)
            title.measure(inRoom, anyHeight)
        }
        val height = titles.indices.maxOf { topOf(it, full) + titles[it].measuredHeight }.coerceAtLeast(full.height)
        setMeasuredDimension(width, resolveSize(paddingTop + height + paddingBottom, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val full = line ?: return
        titles.forEachIndexed { place, title ->
            val start = paddingStart + if (place == 0) 0 else pair.second ?: 0
            val left = if (layoutDirection == LAYOUT_DIRECTION_RTL) width - start - title.measuredWidth else start
            val top = paddingTop + topOf(place, full)
            title.layout(left, top, left + title.measuredWidth, top + title.measuredHeight)
        }
    }

    // On the first title's line, or on one of its own under it.
    private fun topOf(place: Int, full: Line): Int {
        val under = place > 0 && pair.second == null
        val first = titles.first()
        return if (under) {
            full.baseline - first.baseline + first.measuredHeight
        } else {
            full.baseline - titles[place].baseline
        }
    }

    private fun widthOf(title: TextView, size: Float): Int {
        val paint = TextPaint(title.paint)
        paint.textSize = size
        return ceil(paint.measureText(title.text.toString())).toInt()
    }

    override fun getAccessibilityClassName(): CharSequence = TabWidget::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        AccessibilityNodeInfoCompat.wrap(info).setCollectionInfo(
            CollectionInfoCompat.obtain(1, childCount, false, CollectionInfoCompat.SELECTION_MODE_SINGLE)
        )
    }

    // Read as a tab, which of how many and whether it is the one showing.
    private class TabRole(private val place: Int) : AccessibilityDelegateCompat() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            info.roleDescription = host.context.getString(R.string.tab_short)
            info.setCollectionItemInfo(CollectionItemInfoCompat.obtain(0, 1, place, 1, false, host.isSelected))
        }
    }
}

// The two titles in a width, in px: the size they take, and where the second
// starts from the first's start, null for on a line of its own under it.
internal data class TitlePair(val size: Float, val second: Int?) {
    companion object {
        // Side by side at the full size, else smaller, down to the size a
        // page's title has (least), else one under the other.
        fun of(room: Int, gap: Int, full: Float, least: Float, widthsAt: (Float) -> List<Int>): TitlePair {
            val sizes = generateSequence(full) { it - 1 }.takeWhile { it > least } + least
            for (size in sizes) {
                val (first, second) = widthsAt(size)
                // The spacing of the two: as far apart as the first is from
                // the screen's edge.
                val start = first + gap
                if (start + second <= room) return TitlePair(size, start)
            }
            return TitlePair(sizes.firstOrNull { widthsAt(it).max() <= room } ?: least, null)
        }
    }
}

// The title of the tab that isn't showing: the title's colour taken toward the
// page's, as far in a light Settings as in a dark one and in any colour.
internal object DimTitle {
    fun of(ink: Int, page: Int): Int {
        val target = (ContrastRatio.of(ink, page) / 2).coerceIn(ContrastRatio.TEXT_MIN, CONTRAST)
        return generateSequence(1f) { it - STEP }.takeWhile { it > 0f }
            .map { ContrastRatio.mix(ink, page, it) }
            .firstOrNull { ContrastRatio.of(it, page) >= target } ?: ink
    }

    private const val CONTRAST = 4.0
    private const val STEP = 0.02f
}
