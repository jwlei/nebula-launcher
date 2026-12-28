package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.marginTop
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.feedShade
import com.supernova.launcher.ui.SearchBarButtons
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.SearchBarView
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import kotlin.math.roundToInt

// Nebula: the Feed page's preview, a miniature of the feed as FeedController
// styles it: its shade, the search bar it embeds (the home bar's look with the
// feed's own buttons) and its first cards (names, FeedPreviewCards) on the
// card's own plate (bg_feed_card). show() restyles it in place, so it follows
// a slider.
// dims: whether it fades while the feed is off, as the page's rows do; not in
// a colour sheet, which shows the colours as they are.
@android.annotation.SuppressLint("ViewConstructor") // Only ever made in code.
internal class FeedPreview(
    context: Context,
    names: List<String>,
    private val dims: Boolean
) : LinearLayout(context) {

    private class Card(val plate: GradientDrawable, val title: TextView, val lines: List<View>, val mark: View)

    private val density = resources.displayMetrics.density
    val bar = SearchBarView(context).apply {
        interactive = false
        isClickable = false
        isLongClickable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }
    private val cards: List<Card>
    // The cards' blurs, for the preview that stages them.
    val blurs = mutableListOf<BackdropDrawable>()

    init {
        orientation = VERTICAL
        // A card cut off shows down to the foot (FeedFit).
        clipToPadding = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        val side = dp(SIDE_DP)
        setPadding(side, dp(TOP_DP), side, dp(TOP_DP))
        addView(bar, LayoutParams(LayoutParams.MATCH_PARENT, dp(BAR_DP)))
        cards = names.mapIndexed { at, name -> card(name, lines = at + 1) }
    }

    // A card as the feed lays one out (item_feed_custom): its name over its
    // content, here lines of text and a mark in its accent.
    private fun card(name: String, lines: Int): Card {
        val plate = AppCompatResources.getDrawable(context, R.drawable.bg_feed_card)?.mutate() as? GradientDrawable
            ?: GradientDrawable()
        val box = LinearLayout(context).apply {
            orientation = VERTICAL
            val pad = resources.getDimensionPixelSize(R.dimen.space_md)
            setPadding(pad, pad, pad, pad)
            background = BackdropDrawable.from(plate, SurfaceId.CARDS).also { blurs += it }
        }
        val title = TextView(context).apply {
            text = name
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.text_body))
        }
        box.addView(title)
        val rows = List(lines) { View(context) }
        rows.forEachIndexed { at, row ->
            val share = if (at == rows.lastIndex) LINE_SHORT else LINE_LONG
            val params = LayoutParams((dp(LINE_WIDTH_DP) * share).roundToInt(), dp(LINE_DP))
            params.topMargin = dp(LINE_GAP_DP)
            box.addView(row, params)
        }
        val mark = View(context)
        val row = FrameLayout(context).apply {
            addView(mark, FrameLayout.LayoutParams(dp(MARK_DP), dp(MARK_DP), Gravity.END or Gravity.CENTER_VERTICAL))
        }
        box.addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(box, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(CARD_GAP_DP)
        })
        return Card(box.background as GradientDrawable, title, rows, mark)
    }

    // While its card grows or shrinks a cut-off card shows as far as it goes.
    var resizing = false
        set(value) {
            field = value
            requestLayout()
        }

    // How much taller it is with all its cards.
    var cutOff = 0
        private set

    // How much of the space over it is left out.
    private var lift = 0

    // As tall as the room a page has for it lets it be (FeedFit).
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val whole = measuredHeight
        cutOff = 0
        lift = 0
        val most = PreviewRoom.inSpec(heightMeasureSpec) ?: return
        var foot = paddingTop
        val places = children.filter { it.isVisible }.map { view ->
            val top = foot + view.marginTop
            foot = top + view.measuredHeight
            top..foot
        }.toList().takeLast(cards.size)
        val fit = FeedFit.of(places, paddingBottom, most, dp(EDGE_LEAST_DP)..dp(EDGE_MOST_DP), dp(SPARE_DP))
        lift = fit.lift
        setMeasuredDimension(measuredWidth, if (resizing) minOf(whole, maxOf(fit.height, most)) else fit.height)
        cutOff = whole - measuredHeight
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        if (lift > 0) children.forEach { it.offsetTopAndBottom(-lift) }
    }

    // As FeedController.applyStyle styles the feed.
    fun show(prefs: LauncherPrefs) {
        alpha = if (dims && !prefs.feedEnabled) OFF_ALPHA else 1f
        setBackgroundColor(feedShade(prefs))
        val styles = Styles.resolve(context, prefs)
        bar.visibility = if (prefs.feedShowSearch) VISIBLE else GONE
        val buttons = SearchBarButtons.decode(prefs.feedBarButtons).map { it.name }
        val config = SearchBarConfig.decode(prefs.searchBarConfig).desktop.copy(chips = buttons)
        val cast = com.supernova.launcher.ui.theme.SurfaceShadows.of(prefs, SurfaceId.SEARCH_BAR)
        bar.apply(config, styles.of(SurfaceId.SEARCH_BAR), cast)
        val look = styles.of(SurfaceId.CARDS)
        cards.forEach { card ->
            card.plate.setColor(look.surface)
            SurfaceBorder.apply(card.plate, look.outline, density)
            card.title.setTextColor(look.text)
            card.lines.forEach { it.background = pill(ColorUtils.setAlphaComponent(look.text, LINE_ALPHA)) }
            card.mark.background = pill(look.accent)
        }
    }

    private fun pill(color: Int) = GradientDrawable().apply {
        cornerRadius = dp(LINE_DP).toFloat()
        setColor(color)
    }

    private fun dp(value: Int): Int = (value * density).roundToInt()

    private companion object {
        const val SIDE_DP = 16
        const val TOP_DP = 12

        // Of that, what may go, and how much of a card cut off shows.
        const val SPARE_DP = 8
        const val EDGE_LEAST_DP = 16
        const val EDGE_MOST_DP = 18
        // As the Feed lays its bar out (view_feed_pane).
        const val BAR_DP = 56
        const val CARD_GAP_DP = 12
        const val LINE_DP = 6
        const val LINE_GAP_DP = 8
        const val LINE_WIDTH_DP = 200
        const val LINE_LONG = 0.8f
        const val LINE_SHORT = 0.5f
        const val LINE_ALPHA = 0x59
        const val MARK_DP = 12
        // As the page's rows that wait on the feed (SettingsAdapter).
        const val OFF_ALPHA = 0.38f
    }
}
