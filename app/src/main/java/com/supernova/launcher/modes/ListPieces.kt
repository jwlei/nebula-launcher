package com.supernova.launcher.modes

import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.AlphabetLook
import com.supernova.launcher.ui.AlphabetScrollerView
import com.supernova.launcher.ui.FastScrollMath
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// The A-Z list's pieces as drawn. They know nothing of the launcher round
// them (ListScreen), so Settings' preview draws the same views.

// The rows: the favorites, then every app.
class ListPiece(context: Context) : HomePieceFrame(context) {

    val recycler = RecyclerView(context)

    // A tap on no app.
    var onEmptyTap: () -> Unit = {}

    private var look: ListLook? = null
    private var lower = 0

    init {
        recycler.layoutManager = LinearLayoutManager(context)
        recycler.clipToPadding = false
        recycler.isVerticalFadingEdgeEnabled = true
        recycler.setFadingEdgeLength(dp(FADE_DP))
        recycler.overScrollMode = OVER_SCROLL_NEVER
        // Rows change as a finger slides over the letters, many times a second.
        recycler.itemAnimator = null
        recycler.addOnItemTouchListener(EmptyTaps())
        addView(recycler, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    private inner class EmptyTaps : RecyclerView.SimpleOnItemTouchListener() {
        private val taps = android.view.GestureDetector(
            context,
            object : android.view.GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapUp(e: MotionEvent): Boolean {
                    if (isEmptyAt(e.x, e.y)) onEmptyTap()
                    return false
                }
            }
        ).apply { setIsLongpressEnabled(false) }

        override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
            taps.onTouchEvent(e)
            return false
        }
    }

    fun isEmptyAt(x: Float, y: Float): Boolean = recycler.findChildViewUnder(x, y) !is AppRow

    // The apps have a hold of their own.
    override fun holdsAt(x: Float, y: Float): Boolean = isEmptyAt(x, y)

    fun wear(look: ListLook) {
        this.look = look
        rest(lower)
    }

    // The rows' room. lower: how far down a letter's few apps start, near
    // the finger.
    fun rest(lower: Int) {
        this.lower = lower
        val side = dp(look?.list?.marginSide ?: return)
        recycler.setPadding(side, lower, side, dp(LAST_ROW_DP))
    }

    // How far down a letter's rows start for their middle to be at y, with
    // all of them in the piece where they fit.
    fun lowered(count: Int, rows: AppRowLook, y: Float): Int {
        val rowsHeight = (dp(maxOf(rows.iconSize, AppRow.MIN_HEIGHT_DP)) + dp(rows.gap)) * count
        val lowest = height - dp(LAST_ROW_DP) - rowsHeight
        return (y.toInt() - rowsHeight / 2).coerceIn(0, lowest.coerceAtLeast(0))
    }

    fun scrollTo(position: Int, smooth: Boolean) {
        val manager = recycler.layoutManager as LinearLayoutManager
        if (!smooth) {
            manager.scrollToPositionWithOffset(position, 0)
            return
        }
        val scroller = object : LinearSmoothScroller(context) {
            override fun getVerticalSnapPreference(): Int = SNAP_TO_START
        }
        scroller.targetPosition = position
        manager.startSmoothScroll(scroller)
    }

    private companion object {
        const val FADE_DP = 32
        const val LAST_ROW_DP = 40
    }
}

// The letters, down the middle of whatever room they are given.
class LettersPiece(context: Context) : HomePieceFrame(context) {

    val letters = AlphabetScrollerView(context)
    private val plate = View(context)
    private var look: LettersLook? = null

    // Longer than elsewhere: a finger resting on a letter reads its apps.
    override val holdMs: Long = HOLD_MS

    init {
        addView(plate, LayoutParams(dp(PLATE_WIDTH_DP), LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL))
        addView(letters, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        letters.setPadding(0, dp(END_DP), 0, dp(END_DP))
    }

    fun wear(prefs: LauncherPrefs, look: ListLook, sections: List<String>) {
        val column = look.list.letters
        this.look = column
        val surface = Styles.resolve(context, prefs).of(SurfaceId.LETTERS)
        val ink = if (column.plate && column.color.isEmpty()) surface.text else look.color(column.color)
        letters.setColors(ink, surface.accent, surface.surface or OPAQUE)
        letters.sections = { sections.mapIndexed { index, label -> FastScrollMath.Section(label, index) } }
        plate.isVisible = column.plate && !column.autoHide && sections.isNotEmpty()
        plate.background = plateOf(surface.surface, PLATE_WIDTH_DP / 2f)
        Backdrop.apply(plate, SurfaceId.LETTERS)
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
        letters.edgeDp = width / 2f / metrics.density
        letters.look = AlphabetLook(
            (height - dp(END_DP) * 2).coerceAtLeast(1) / metrics.heightPixels.toFloat(),
            column.autoHide, column.haptic, column.bubble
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

    fun wear(prefs: LauncherPrefs) {
        val surface = Styles.resolve(context, prefs).of(SurfaceId.LETTERS)
        button.background = plateOf(surface.surface, BUTTON_DP / 2f)
        button.setColorFilter(surface.text)
        Backdrop.apply(button, SurfaceId.LETTERS)
    }

    private companion object {
        const val BUTTON_DP = 48
    }
}
