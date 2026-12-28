package com.supernova.launcher.ui.settings

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.text.TextPaint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TabWidget
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.CollectionInfoCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.CollectionItemInfoCompat
import com.supernova.launcher.R
import com.supernova.launcher.ui.Motion
import com.supernova.launcher.ui.TabLine
import com.supernova.launcher.ui.theme.ContrastRatio
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

// Nebula: the Settings and Theme tabs as the large title over the two main
// lists (activity_settings): the names side by side, the one showing in the
// title's colour over a short line in the accent (TabLine), the other dimmed. Each
// is centred in its own half of the width, over the two lock buttons, and the
// half takes its taps. They scroll away with the list. A sideways swipe over
// the rows goes between them too (SettingsTabSwipe), the line and the colours
// following the finger.
class SettingsTabTitles(context: Context, attrs: AttributeSet) : ViewGroup(context, attrs) {

    // A tab tapped, the one showing included, or swiped to: its place.
    var onPick: (Int) -> Unit = {}

    // The place of the tab whose page shows.
    var current = 0
        set(value) {
            val another = value != field
            field = value
            titles.forEachIndexed { place, title -> title.isSelected = place == value }
            // Set again as the page is drawn anew, it leaves a move or a
            // swipe under way alone.
            if (another) goTo(value)
        }

    // How long the line takes from one title to the other after a tap, 0 to
    // jump: the launcher's animation settings (SettingsActivity).
    var moveMs: () -> Long = { 0L }

    // Where the line is, from the first title (0) to the second (1).
    private var shownAt = 0f
    private var move: ValueAnimator? = null

    private val density = resources.displayMetrics.density
    private val mark = TabLine.shape(density)

    private lateinit var titles: List<TextView>
    private val gap = resources.getDimensionPixelSize(R.dimen.space_sm)

    // At the usual font size the two are side by side in every language, on
    // the narrowest phones too. A larger one is not made that much smaller
    // again: from a page title's size on they take two lines.
    private val leastSize = resources.getDimension(
        if (resources.configuration.fontScale > 1f) R.dimen.text_headline else R.dimen.text_body
    )
    private val ink = context.getColor(R.color.settingsText)
    private var dimmed = ink

    // The first title as it stands at its full size, whose line both keep in
    // any size, so it is the same one in every language.
    private class Line(val size: Float, val height: Int, val baseline: Int)

    private var line: Line? = null
    private var pair = TitlePair(0f, sideBySide = true)

    override fun onFinishInflate() {
        super.onFinishInflate()
        setWillNotDraw(false)
        titles = List(childCount) { getChildAt(it) as TextView }
        titles.forEachIndexed { place, title ->
            title.setOnClickListener { onPick(place) }
            ViewCompat.setAccessibilityDelegate(title, TabRole(place))
        }
        ViewCompat.setAccessibilityDelegate(this, TabsRole(titles.size))
        current = 0
        show(0f)
    }

    // The next tab's page slides in beside the one showing: at is how far
    // from the first tab to the second that is, and the line and the colours
    // go along.
    fun follow(at: Float) {
        move?.cancel()
        show(at)
    }

    private fun goTo(place: Int) {
        // Swiped there already, or out of sight: nothing to play.
        if (shownAt == place.toFloat() || !isShown) return follow(place.toFloat())
        move?.cancel()
        move = ValueAnimator.ofFloat(shownAt, place.toFloat()).apply {
            duration = moveMs()
            interpolator = Motion.MOVE
            addUpdateListener { show(it.animatedValue as Float) }
            start()
        }
    }

    private fun show(at: Float) {
        shownAt = at
        titles.forEachIndexed { place, title ->
            title.setTextColor(ContrastRatio.mix(dimmed, ink, (1 - abs(at - place)).coerceIn(0f, 1f)))
        }
        invalidate()
    }

    // The page's colour, which the title of the other tab is dimmed toward,
    // and the accent, the line's.
    fun wear(@ColorInt page: Int, @ColorInt accent: Int) {
        dimmed = DimTitle.of(ink, page)
        mark.setTint(accent)
        show(shownAt)
    }

    // In the middle of the room a title has under its letters, so it takes none
    // of its own.
    override fun onDraw(canvas: Canvas) {
        val (first, second) = titles
        fun middle(title: View) = (title.left + title.right) / 2f
        fun top(title: View) = title.bottom - (title.paddingBottom + TabLine.HEIGHT_DP * density) / 2
        val (left, right) = TabLine.ends(middle(first), middle(second), shownAt, TabLine.WIDTH_DP * density)
        val top = (top(first) + (top(second) - top(first)) * shownAt).roundToInt()
        val height = (TabLine.HEIGHT_DP * density).roundToInt()
        mark.setBounds(left.roundToInt(), top, right.roundToInt(), top + height)
        mark.draw(canvas)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val room = (width - paddingLeft - paddingRight).coerceAtLeast(0)
        val anyHeight = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        val full = line ?: titles.first().let { first ->
            first.measure(anyHeight, anyHeight)
            Line(first.textSize, first.measuredHeight, first.baseline).also { line = it }
        }
        pair = TitlePair.of(room, gap, full.size, leastSize) { size -> titles.maxOf { widthOf(it, size) } }
        val wide = if (pair.sideBySide) TitlePair.half(room, gap) else room
        val itsWidth = MeasureSpec.makeMeasureSpec(wide, MeasureSpec.EXACTLY)
        for (title in titles) {
            if (title.textSize != pair.size) title.setTextSize(TypedValue.COMPLEX_UNIT_PX, pair.size)
            title.measure(itsWidth, anyHeight)
        }
        val height = titles.indices.maxOf { topOf(it, full) + titles[it].measuredHeight }.coerceAtLeast(full.height)
        setMeasuredDimension(width, resolveSize(paddingTop + height + paddingBottom, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val full = line ?: return
        titles.forEachIndexed { place, title ->
            val start = paddingStart + if (pair.sideBySide) place * (title.measuredWidth + gap) else 0
            val left = if (layoutDirection == LAYOUT_DIRECTION_RTL) width - start - title.measuredWidth else start
            val top = paddingTop + topOf(place, full)
            title.layout(left, top, left + title.measuredWidth, top + title.measuredHeight)
        }
    }

    // On the first title's line, or on one of its own under it.
    private fun topOf(place: Int, full: Line): Int {
        val under = place > 0 && !pair.sideBySide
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

    // Read as a row of so many tabs.
    private class TabsRole(private val count: Int) : AccessibilityDelegateCompat() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            info.className = TabWidget::class.java.name
            info.setCollectionInfo(
                CollectionInfoCompat.obtain(1, count, false, CollectionInfoCompat.SELECTION_MODE_SINGLE)
            )
        }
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

// The two titles in a width, in px: the size they take, and whether each has a
// half of it or a line of its own.
internal data class TitlePair(val size: Float, val sideBySide: Boolean) {
    companion object {
        fun half(room: Int, gap: Int): Int = (room - gap) / 2

        // Side by side at the full size, else smaller, down to the least one,
        // so neither leaves its half; else one under the other. widestAt: the longer title's width at a size.
        fun of(room: Int, gap: Int, full: Float, least: Float, widestAt: (Float) -> Int): TitlePair {
            val sizes = generateSequence(full) { it - 1 }.takeWhile { it > least } + least
            sizes.firstOrNull { widestAt(it) <= half(room, gap) }?.let { return TitlePair(it, sideBySide = true) }
            return TitlePair(sizes.firstOrNull { widestAt(it) <= room } ?: least, sideBySide = false)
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
