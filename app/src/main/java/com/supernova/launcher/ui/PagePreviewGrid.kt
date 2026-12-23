package com.supernova.launcher.ui

import android.content.Context
import android.util.Size
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import com.supernova.launcher.R
import kotlin.math.roundToInt

// Nebula: the two ways Desktop previews lays out its pages: a row that
// scrolls sideways, or a grid with as many in sight as stay large enough.

// What the grid keeps to, in px. controls: the height of what is under a
// picture. gap: between two side by side. leastCell: the width the controls
// and the gap need. leastSide: the shorter side of the smallest picture that
// still shows a page well enough for all of them to be in sight.
internal data class PreviewGridLimits(val controls: Int, val gap: Int, val leastCell: Int, val leastSide: Int)

// fits: all pages are in sight; else the grid scrolls.
internal data class PreviewGridFit(val columns: Int, val cellWidth: Int, val pictureWidth: Int, val fits: Boolean)

// How many columns show the pages largest in a room of that size. The room
// and each column have a gap at their end.
internal class PreviewGridMath(
    private val roomWidth: Int,
    private val roomHeight: Int,
    private val screen: PreviewScreen,
    private val limits: PreviewGridLimits
) {
    private val wide = screen.width > screen.height
    private val leastWidth =
        if (wide) limits.leastSide * screen.width / screen.height else limits.leastSide

    // When they don't all fit at the smallest size, as many columns as do
    // share the width, and the grid scrolls.
    fun fit(pages: Int): PreviewGridFit {
        val cell = maxOf(limits.leastCell, leastWidth + limits.gap)
        val most = (roomWidth / cell).coerceIn(1, maxOf(1, pages))
        // A wide screen's grid is wide too.
        val offered = (1..most).filter { !wide || it > rows(pages, it) }.ifEmpty { listOf(most) }
        val best = offered.maxBy { pictureWidth(pages, it) }
        val fits = pictureWidth(pages, best) >= leastWidth
        val columns = if (fits) best else most
        val room = roomWidth / columns
        val picture = if (fits) pictureWidth(pages, best) else minOf(room - limits.gap, screen.width / 2)
        return PreviewGridFit(
            columns, maxOf(limits.leastCell, picture + limits.gap).coerceAtMost(room), picture.coerceAtLeast(1), fits
        )
    }

    fun rows(pages: Int, columns: Int): Int = (pages + columns - 1) / columns

    // The widest a picture can be with every row in sight. Never more than
    // half the screen: a page alone would else look like the page itself.
    private fun pictureWidth(pages: Int, columns: Int): Int {
        val across = roomWidth / columns - limits.gap
        val down = roomHeight / rows(pages, columns) - limits.controls
        return minOf(across, down * screen.width / screen.height, screen.width / 2)
    }

    companion object {
        // The row's pictures, in a room that high: most of the screen's
        // width, with a part of the pages beside it in sight.
        private const val ROW_PART = 0.59f

        fun rowPicture(screen: PreviewScreen, roomHeight: Int, limits: PreviewGridLimits): Int {
            val down = (roomHeight - limits.controls) * screen.width / screen.height
            val least = minOf(limits.leastCell - limits.gap, screen.width)
            return minOf((screen.width * ROW_PART).roundToInt(), down).coerceAtLeast(least)
        }
    }
}

// Every size of one build of the previews, measured on the window as it is.
internal class PreviewSizes(window: View, pages: Int, titleHeight: Int) {
    val screen = PreviewScreen.of(window)
    val insets: Insets = ViewCompat.getRootWindowInsets(window)
        ?.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()) ?: Insets.NONE

    // The title's and the bar's parts of the screen, and the accent ring's.
    val top = insets.top + window.dp(PreviewTitle.TOP_DP + UNDER_TITLE_DP) + titleHeight
    val bottom = insets.bottom + window.dp(PreviewBar.BOTTOM_DP + PreviewBar.HEIGHT_DP + OVER_BAR_DP)
    val ring = window.dp(PagePictureView.RING_ROOM_DP)
    val across = screen.width - insets.left - insets.right

    private val down = screen.height - top - bottom - ring
    private val controls = PagePreviewTiles.controlsSize(window.context, pages)
    val gap = window.dp(GAP_DP)
    private val limits =
        PreviewGridLimits(controls.height, gap, controls.width + gap, window.dp(LEAST_SIDE_DP))

    val fit = PreviewGridMath(across - 2 * window.dp(SIDE_DP) + gap, down, screen, limits).fit(pages)
    val grid = screen.picture(fit.pictureWidth, window.dp(PLAIN_CORNER_DP).toFloat())
    val row = screen.picture(
        PreviewGridMath.rowPicture(screen, down, limits), window.dp(PLAIN_CORNER_DP).toFloat()
    )

    // The pictures are taken once for both views, so for the larger.
    val captured: Size = screen.picture(
        PreviewPictures.width(maxOf(grid.width, row.width), pages, screen), 0f
    ).let { Size(it.width, it.height) }

    private companion object {
        const val PLAIN_CORNER_DP = 12
        const val SIDE_DP = 16
        const val GAP_DP = 12
        const val UNDER_TITLE_DP = 5
        const val OVER_BAR_DP = 10
        const val LEAST_SIDE_DP = 96
    }
}

// What holds the pages' columns and scrolls them. Taps beside it fall
// through room to the scrim.
internal class PreviewBoard(context: Context, val grid: Boolean) {

    val room = FrameLayout(context)
    val scroll: FrameLayout = if (grid) ScrollView(context) else HorizontalScrollView(context)
    // A column for each page.
    val pages: ViewGroup = if (grid) GridLayout(context) else LinearLayout(context)

    init {
        scroll.isHorizontalScrollBarEnabled = false
        scroll.isVerticalScrollBarEnabled = false
        scroll.isClickable = false
        pages.id = if (grid) R.id.desktop_previews_grid else R.id.desktop_previews_row
        val width = if (grid) ViewGroup.LayoutParams.MATCH_PARENT else ViewGroup.LayoutParams.WRAP_CONTENT
        scroll.addView(pages, FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT))
        room.addView(
            scroll,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
            )
        )
    }

    // The pages fill most of the screen: a tap between them closes the
    // previews, as one beside them does. No stop for a screen reader.
    fun onTapBeside(close: () -> Unit) {
        pages.setOnClickListener { close() }
        pages.isFocusable = false
        pages.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    // Before the columns are added: the grid takes a new count only empty.
    fun place(sizes: PreviewSizes) {
        val insets = sizes.insets
        val scrolls = pages is GridLayout && !sizes.fit.fits
        if (pages is GridLayout) {
            pages.columnCount = sizes.fit.columns
            val columns = sizes.fit.columns * sizes.fit.cellWidth
            // The last column's gap is no part of what is centred.
            val start = (sizes.across - columns + sizes.gap) / 2
            val end = (sizes.across - columns - start).coerceAtLeast(0)
            // One that scrolls runs on under the bar, and its end stops over it.
            pages.setPaddingRelative(start, sizes.ring, end, if (scrolls) sizes.bottom else 0)
        } else {
            // Room for the first and the last page to stand in the middle too.
            val end = (sizes.across - sizes.row.width) / 2
            pages.setPadding(end, sizes.ring, end, 0)
        }
        room.setPadding(insets.left, sizes.top, insets.right, if (scrolls) 0 else sizes.bottom)
    }

    fun show(page: Int) {
        val column = pages.getChildAt(page) ?: return
        val picture = column.pagePicture ?: return
        scroll.scrollTo(
            column.left + picture.left + (picture.width - scroll.width) / 2,
            column.top + (column.height - scroll.height + pages.paddingBottom) / 2
        )
    }

    // The wallpaper is there to draw, or known not to be. An overscroll
    // that stretches would draw the pages apart from the shade they open.
    fun redraw(openings: Boolean) {
        if (openings) scroll.overScrollMode = View.OVER_SCROLL_NEVER
        pages.children.forEach { it.pagePicture?.invalidate() }
    }
}
