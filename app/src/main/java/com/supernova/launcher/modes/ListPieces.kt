package com.supernova.launcher.modes

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.AlphabetLook
import com.supernova.launcher.ui.AlphabetScrollerView
import com.supernova.launcher.ui.EmptyTaps
import com.supernova.launcher.ui.FastScrollMath
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.RestLine
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import kotlin.math.abs

// The A-Z list's pieces as drawn. They know nothing of the launcher round
// them (ListScreen), so Settings' preview draws the same views.

// The rows: the favorites, then every app, on their backgrounds.
class ListPiece(context: Context) : HomePieceFrame(context) {

    val recycler: RecyclerView = FadingList(context)

    // A tap on no app.
    var onEmptyTap: () -> Unit = {}

    // How much of the list the favorites have to themselves until it is
    // scrolled: all of it, and less in a preview, to show the apps too.
    var favoritesShare: Float = 1f

    val backgrounds = ListBackgrounds(this, recycler)
    private var look: ListLook? = null
    private var lower = 0
    private var under = 0

    // The list's height changed, and is laid out: the screen was turned or
    // unfolded, or the piece resized.
    var onResized: () -> Unit = {}

    // A letter over its apps, and one line of them, as tall as this look
    // draws them.
    private var letterHeight = 0
    private var appHeight = 0

    // One column, or a letter's tiles in several with the rest across them.
    private val lines = LockableLines(context).apply {
        spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
            override fun getSpanSize(position: Int): Int =
                if ((recycler.adapter as? HomeListAdapter)?.isApp(position) == true) 1 else spanCount
        }
    }

    private val restLine = RestLine(context) { (recycler.adapter as? HomeListAdapter)?.isLined(it) == true }

    init {
        recycler.layoutManager = lines
        recycler.addItemDecoration(restLine)
        recycler.clipToPadding = false
        recycler.isVerticalFadingEdgeEnabled = true
        recycler.setFadingEdgeLength(dp(FADE_DP))
        recycler.overScrollMode = OVER_SCROLL_NEVER
        // Rows change as a finger slides over the letters, many times a second.
        recycler.itemAnimator = null
        recycler.addOnItemTouchListener(EmptyTaps(recycler, { x, y -> recycler.itemAt(x, y) }) { onEmptyTap() })
        addView(recycler, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        recycler.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top != oldBottom - oldTop) {
                post {
                    (recycler.adapter as? HomeListAdapter)?.resized()
                    onResized()
                }
            }
        }
    }

    private fun favoritesRoom(): Int = ((recycler.measuredHeight - recycler.paddingTop) * favoritesShare).toInt()

    fun itemAt(x: Float, y: Float): View? = recycler.itemAt(x - recycler.left, y - recycler.top)

    // FavoritesSection.folderRead, while the favorites show.
    fun folderRead(): View? =
        recycler.children.filterIsInstance<FavoritesSection>().firstOrNull()?.folderRead()

    // The apps and widgets have a hold of their own.
    override fun holdsAt(x: Float, y: Float): Boolean = itemAt(x, y) == null

    fun wear(look: ListLook) {
        if (look !== this.look) {
            letterHeight = LetterRow.heightOf(context, look)
            appHeight = AppRow.heightOf(context, look)
        }
        this.look = look
        restLine.color = look.color(look.list.appsLook.color)
        lines.spanCount = if (look.list.grid) look.list.columns.coerceAtLeast(1) else 1
        lines.locked = look.list.scrollLock
        (recycler.adapter as? HomeListAdapter)?.room = ::favoritesRoom
        backgrounds.wear(look)
        rest(lower, under)
    }

    // Where the rows' room starts, and where it ends clear of the fade.
    val roomTop: Int get() = if (look?.list?.container == true) dp(CONTAINER_TOP_DP) else 0
    val roomBottom: Int get() = recycler.height - dp(LAST_ROW_DP)

    // The rows' room. lower: how far down it they start: a letter's few apps
    // near the finger, all the letters where the first is to stand
    // (LetterStand). under: what the last letter needs under it to reach its
    // place.
    fun rest(lower: Int, under: Int = 0) {
        this.lower = lower
        this.under = under
        val side = dp(look?.list?.marginSide ?: return)
        recycler.setPadding(side, roomTop + lower, side, maxOf(dp(LAST_ROW_DP), under))
    }

    // How far down a letter's rows start for their middle to be at y, with
    // all of them in the piece where they fit.
    fun lowered(count: Int, y: Float): Int {
        val rowsHeight = ListRows.height(count, lines.spanCount, appHeight, letterHeight)
        val lowest = roomBottom - rowsHeight
        return (y.toInt() - rowsHeight / 2).coerceIn(0, lowest.coerceAtLeast(0))
    }

    // How tall a letter of so many rows is, itself and its apps.
    fun heightOf(count: Int): Int = letterHeight + appHeight * (ListRows.lines(count, lines.spanCount) - 1)

    // offset: how far under the rows' own top (rest) that row goes.
    fun scrollTo(position: Int, smooth: Boolean, offset: Int = 0) {
        // A locked list only jumps: a smooth scroll is a scroll all the same.
        if (!smooth || lines.locked) {
            lines.scrollToPositionWithOffset(position, offset)
            return
        }
        val scroller = object : LinearSmoothScroller(context) {
            override fun calculateDtToFit(start: Int, end: Int, boxStart: Int, boxEnd: Int, snap: Int): Int =
                boxStart + offset - start
        }
        scroller.targetPosition = position
        // From far off it starts close by: at its steady pace, every app
        // from Z back to the favorites took seconds.
        val first = lines.findFirstVisibleItemPosition()
        if (abs(first - position) > NEAR_ROWS) {
            lines.scrollToPositionWithOffset(position + if (first > position) NEAR_ROWS else -NEAR_ROWS, offset)
        }
        recycler.post { lines.startSmoothScroll(scroller) }
    }

    private companion object {
        const val FADE_DP = 32
        const val NEAR_ROWS = 12
        const val LAST_ROW_DP = 40
        const val CONTAINER_TOP_DP = 8
    }
}

// No finger scrolls the rows while locked (HomeList.scrollLock). A jump to
// a row still lands: it is a layout, not a scroll.
private class LockableLines(context: Context) : GridLayoutManager(context, 1) {
    var locked = false
    override fun canScrollVertically(): Boolean = !locked && super.canScrollVertically()
}

// The rows fade out at the list's own edges. A view fades inside its padding,
// and rows scrolled into that were drawn in full past the fade.
private class FadingList(context: Context) : RecyclerView(context) {
    // Its rows scroll past its padding, and the piece round it lets what is in
    // it draw outside: nothing else kept them from going on over the page.
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        clipBounds = Rect(0, 0, w, h)
    }

    override fun isPaddingOffsetRequired(): Boolean = true
    override fun getLeftPaddingOffset(): Int = -paddingLeft
    override fun getTopPaddingOffset(): Int = -paddingTop
    override fun getRightPaddingOffset(): Int = paddingRight
    override fun getBottomPaddingOffset(): Int = paddingBottom
}

// The app or favorite widget there, in the list's own coordinates.
internal fun RecyclerView.itemAt(x: Float, y: Float): View? = when (val row = findChildViewUnder(x, y)) {
    is AppRow -> row
    is FavoritesSection -> row.itemAt(x - row.left, y - row.top)
    else -> null
}

// The letters, down the middle of whatever room they are given.
class LettersPiece(context: Context) : HomePieceFrame(context) {

    val letters = AlphabetScrollerView(context)
    private val plate = View(context)
    private var look: LettersLook? = null

    // Longer than elsewhere: beside the letters, a finger may be meant for them.
    override val holdMs: Long = HOLD_MS

    // A finger resting on a letter reads its apps, however long it stays.
    override fun holdsAt(x: Float, y: Float): Boolean = !letters.takes(x - letters.left)

    init {
        addView(plate, LayoutParams(dp(PLATE_WIDTH_DP), LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL))
        addView(letters, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        letters.setPadding(0, dp(END_DP), 0, dp(END_DP))
    }

    fun wear(prefs: LauncherPrefs, look: ListLook, sections: List<String>) {
        val column = look.list.letters
        this.look = column
        val surface = Styles.resolve(context, prefs).of(SurfaceId.LETTERS)
        val ink = LabelStyler.parseColor(column.color, if (column.plate) surface.text else look.ink)
        letters.setColors(ink, LabelStyler.parseColor(column.markColor, surface.accent), surface.surface or OPAQUE)
        letters.sections = { sections.mapIndexed { index, label -> FastScrollMath.Section(label, index) } }
        plate.isVisible = column.plate && !column.autoHide && sections.isNotEmpty()
        plate.wearSurface(surface, SurfaceId.LETTERS, PLATE_WIDTH_DP / 2f)
        val inset = if (look.panel != null) dp(END_DP) else 0
        plate.standIn(0, inset)
        fit()
        letters.refresh()
    }

    // The column fills the piece, and its wave swells toward the middle of
    // the screen, whichever side the piece is on.
    private fun fit() {
        val column = look ?: return
        val metrics = resources.displayMetrics
        val within = (parent as? ViewGroup)?.width ?: 0
        letters.onLeft = within > 0 && left + right < within
        val middle = width / 2f / metrics.density
        letters.look = AlphabetLook(
            (height - dp(END_DP) * 2).coerceAtLeast(1) / metrics.heightPixels.toFloat(),
            column.autoHide, column.haptic, column.bubble,
            stripDp = middle + STRIP_PAST_LETTERS_DP, edgeDp = middle
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (changed) post(::fit)
    }

    private companion object {
        const val HOLD_MS = 900L
        const val OPAQUE = 0xFF000000.toInt()
        const val PLATE_WIDTH_DP = 28
        // How far past the letters' centre line a touch still counts.
        const val STRIP_PAST_LETTERS_DP = 18f
        const val END_DP = 8
    }
}

// The round search button.
class SearchPiece(context: Context) : HomePieceFrame(context) {

    val button = ImageView(context)

    init {
        button.setImageResource(R.drawable.ic_search)
        button.scaleType = ImageView.ScaleType.CENTER
        button.contentDescription = context.getString(R.string.piece_search)
        addView(button, LayoutParams(dp(BUTTON_DP), dp(BUTTON_DP), Gravity.CENTER))
    }

    // Drawn as the letters' plate is, unless the list gives it colours of
    // its own.
    fun wear(prefs: LauncherPrefs, look: SearchLook) {
        val surface = Styles.resolve(context, prefs).of(SurfaceId.LETTERS)
        button.wearSurface(surface, SurfaceId.LETTERS, BUTTON_DP / 2f)
        if (look.color.isNotEmpty()) {
            (button.background as? GradientDrawable)?.setColor(LabelStyler.parseColor(look.color, surface.surface))
        }
        button.setColorFilter(LabelStyler.parseColor(look.iconColor, surface.text))
    }

    private companion object {
        const val BUTTON_DP = 48
    }
}
