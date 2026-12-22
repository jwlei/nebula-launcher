package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.appcompat.widget.AppCompatImageButton
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.supernova.launcher.R

// Nebula: the two ways Desktop previews lays out its pages: a row that
// scrolls sideways, or a grid with all of them in sight at once.

// What the grid keeps to, in px. controls: the height of the buttons under a
// picture. leastCell: the width they need. leastSide: the shorter side of
// the smallest picture.
internal data class PreviewGridLimits(val controls: Int, val gap: Int, val leastCell: Int, val leastSide: Int)

internal data class PreviewGridFit(val columns: Int, val cellWidth: Int, val pictureWidth: Int)

// How many columns show the pages largest in a room of that size.
internal class PreviewGridMath(
    private val roomWidth: Int,
    private val roomHeight: Int,
    private val screen: PreviewScreen,
    private val limits: PreviewGridLimits
) {
    private val wide = screen.width > screen.height
    private val leastWidth =
        if (wide) limits.leastSide * screen.width / screen.height else limits.leastSide

    // tiles: the pages, and the "+" while it shows. When they don't all fit
    // at the smallest size they keep that size, and the grid scrolls.
    fun fit(tiles: Int): PreviewGridFit {
        val cell = maxOf(limits.leastCell, leastWidth + limits.gap)
        val most = (roomWidth / cell).coerceIn(1, maxOf(1, tiles))
        // A wide screen's grid is wide too.
        val offered = (1..most).filter { !wide || it > rows(tiles, it) }.ifEmpty { listOf(most) }
        val best = offered.maxBy { pictureWidth(tiles, it) }
        val fits = pictureWidth(tiles, best) >= leastWidth
        val columns = if (fits) best else most
        val room = roomWidth / columns
        val picture = if (fits) pictureWidth(tiles, best) else leastWidth.coerceAtMost(room - limits.gap)
        return PreviewGridFit(
            columns, maxOf(limits.leastCell, picture + limits.gap).coerceAtMost(room), picture.coerceAtLeast(1)
        )
    }

    fun rows(tiles: Int, columns: Int): Int = (tiles + columns - 1) / columns

    // The widest a picture can be with every row in sight. Never more than
    // half the screen: a page alone would else look like the page itself.
    private fun pictureWidth(tiles: Int, columns: Int): Int {
        val across = roomWidth / columns - limits.gap
        val down = roomHeight / rows(tiles, columns) - limits.controls - limits.gap
        return minOf(across, down * screen.width / screen.height, screen.width / 2)
    }
}

// Every size of one build of the previews, measured on the window as it is.
internal class PreviewSizes(window: View, tiles: Int) {
    val screen = PreviewScreen.of(window)
    val insets: Insets = ViewCompat.getRootWindowInsets(window)
        ?.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()) ?: Insets.NONE

    // Down to here the button that switches the view has the screen's top.
    val top = insets.top + window.dp(PreviewViewButton.SIZE_DP + 2 * PreviewViewButton.MARGIN_DP)
    val side = window.dp(SIDE_DP)
    private val controls = PagePreviewTiles.controlsSize(window.context)

    val row = screen.picture(screen.width / ROW_PART, window.dp(PLAIN_CORNER_DP).toFloat())
    val rowHeight = row.height + controls.height

    val roomWidth = screen.width - insets.left - insets.right - 2 * side
    val fit = PreviewGridMath(
        roomWidth, screen.height - top - insets.bottom - side, screen,
        PreviewGridLimits(
            controls.height, window.dp(PagePreviewTiles.GAP_DP),
            maxOf(controls.width, window.dp(LEAST_CELL_DP)), window.dp(LEAST_SIDE_DP)
        )
    ).fit(tiles)
    val grid = screen.picture(fit.pictureWidth, window.dp(PLAIN_CORNER_DP).toFloat())

    // The pictures are taken once for both views, so for the larger.
    val captured: PagePreviewShape get() = if (grid.width > row.width) grid else row

    private companion object {
        // The row's pictures are a quarter of the screen.
        const val ROW_PART = 4
        const val PLAIN_CORNER_DP = 6
        const val SIDE_DP = 8
        // Four buttons side by side, each at least 24dp to touch.
        const val LEAST_CELL_DP = 96
        const val LEAST_SIDE_DP = 56
    }
}

// What holds the pages' columns and scrolls them. Taps beside it fall
// through room to the scrim.
internal class PreviewBoard(context: Context, val grid: Boolean) {

    val room = FrameLayout(context)
    val scroll: FrameLayout = if (grid) ScrollView(context) else HorizontalScrollView(context)
    // A column for each page, then the "+".
    val pages: ViewGroup = if (grid) GridLayout(context) else LinearLayout(context)

    init {
        scroll.isHorizontalScrollBarEnabled = false
        scroll.isVerticalScrollBarEnabled = false
        scroll.isClickable = false
        pages.id = if (grid) R.id.desktop_previews_grid else R.id.desktop_previews_row
        if (pages is LinearLayout) {
            pages.gravity = Gravity.CENTER_VERTICAL
            pages.setPadding(context.dp(ROW_END_DP), 0, context.dp(ROW_END_DP), 0)
        }
        val width = if (grid) ViewGroup.LayoutParams.MATCH_PARENT else ViewGroup.LayoutParams.WRAP_CONTENT
        scroll.addView(pages, FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT))
        room.addView(
            scroll,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
            )
        )
    }

    // The grid fills most of the screen: a tap between its pages closes the
    // previews, as one beside the row does. No stop for a screen reader.
    fun onTapBeside(close: () -> Unit) {
        if (!grid) return
        pages.setOnClickListener { close() }
        pages.isFocusable = false
        pages.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    // Before the columns are added: the grid takes a new count only empty.
    fun place(sizes: PreviewSizes) {
        val insets = sizes.insets
        if (pages is GridLayout) {
            pages.columnCount = sizes.fit.columns
            val beside = (sizes.roomWidth - sizes.fit.columns * sizes.fit.cellWidth) / 2
            pages.setPadding(beside, 0, beside, 0)
            room.setPadding(insets.left + sizes.side, sizes.top, insets.right + sizes.side, insets.bottom + sizes.side)
        } else {
            // In the middle of the screen, or under the button in a window
            // so low that they would meet.
            val meets = (sizes.screen.height - sizes.rowHeight) / 2 < sizes.top
            room.setPadding(0, if (meets) sizes.top else 0, 0, 0)
        }
    }

    fun show(page: Int) {
        val column = pages.getChildAt(page) ?: return
        scroll.scrollTo(
            column.left + (column.width - scroll.width) / 2,
            column.top + (column.height - scroll.height) / 2
        )
    }

    private companion object {
        const val ROW_END_DP = 24
    }
}

// Switches between the two, in the screen's top corner. It shows the view a
// tap gives.
internal class PreviewViewButton(context: Context) : AppCompatImageButton(context) {

    init {
        id = R.id.desktop_previews_view
        scaleType = ImageView.ScaleType.CENTER
        setPadding(0, 0, 0, 0)
        background = PressScale.ripple(Color.WHITE, context.dp(SIZE_DP) / 2f)
        PressScale.attach(this)
        layoutParams = FrameLayout.LayoutParams(context.dp(SIZE_DP), context.dp(SIZE_DP), Gravity.TOP or Gravity.END)
    }

    // Clear of the status bar, the navigation bar and the camera.
    fun place(insets: Insets) {
        val margin = dp(MARGIN_DP)
        layoutParams = (layoutParams as FrameLayout.LayoutParams).apply {
            setMargins(insets.left + margin, insets.top + margin, insets.right + margin, 0)
        }
    }

    fun offer(grid: Boolean) {
        setImageResource(if (grid) R.drawable.ic_previews_grid else R.drawable.ic_previews_row)
        contentDescription = context.getString(if (grid) R.string.previews_as_grid else R.string.previews_as_row)
    }

    companion object {
        const val SIZE_DP = 48
        const val MARGIN_DP = 4
    }
}
