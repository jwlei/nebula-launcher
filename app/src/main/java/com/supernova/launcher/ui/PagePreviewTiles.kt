package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Size
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherRepository

// What stands in Desktop previews: each page's column, its picture over its
// controls, and the "+".
internal class PagePreviewTiles(
    private val context: Context,
    private val host: DesktopPreviewsOverlay.Host,
    private val shape: PagePreviewShape,
    // The grid's column width; null in the row, where a column is as wide as
    // what is in it.
    private val cell: Int?,
    // Has a tap run the action while it may. ofPage: a page's own control.
    private val onTap: (view: View, ofPage: Boolean, action: () -> Unit) -> Unit
) {
    // The picture is the column's first child. No bitmap: a page the pager
    // had let go, numbered until it is bound (DesktopPreviewsOverlay.rebuild).
    fun page(page: Int, bitmap: Bitmap?, open: () -> Unit): ViewGroup {
        val pages = host.pageCount()
        val accent = host.accentColor().takeIf { page == host.currentPage() }
        val picture = picture(accent, bitmap?.let(::image) ?: number(page))
        picture.contentDescription = context.getString(R.string.page_desc, page + 1, pages)
        onTap(picture, true, open)
        val controls = controls(page, pages)
        return column(gapAfter = context.dp(GAP_DP)).apply {
            addView(picture)
            addView(controls)
            // Nebula: the controls take a touch a little above them too, short of
            // the page; side by side, they have no gap to share.
            TouchRoom.attach(this, others = { listOf(picture) }) { controls.children.toList() }
        }
    }

    fun add(): View {
        val plus = text("+").apply { setTextSize(TypedValue.COMPLEX_UNIT_SP, PLUS_SP) }
        val picture = picture(accent = null, plus)
        picture.contentDescription = context.getString(R.string.add_page)
        onTap(picture, false) { host.addPage() }
        return column(gapAfter = 0).apply {
            addView(picture)
            isVisible = host.pageCount() < LauncherRepository.MAX_PAGES
        }
    }

    // The grid's columns touch, with the gap inside them.
    private fun column(gapAfter: Int): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        // A second finger is the picture's too (PagePreviewDrag).
        isMotionEventSplittingEnabled = false
        gravity = Gravity.CENTER_HORIZONTAL
        layoutParams = if (cell == null) {
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = gapAfter }
        } else {
            setPadding(0, 0, 0, context.dp(GAP_DP))
            GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.TOP),
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.START)
            ).apply {
                width = cell
                // Left unset they are not zero, and a drag reads them.
                setMargins(0, 0, 0, 0)
            }
        }
    }

    private fun picture(accent: Int?, content: View): PagePictureView =
        PagePictureView(context, shape, accent).apply {
            layoutParams = LinearLayout.LayoutParams(shape.width, shape.height)
            addView(
                content,
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            )
        }

    private fun image(bitmap: Bitmap): View = ImageView(context).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        setImageBitmap(bitmap)
    }

    private fun number(page: Int): View =
        text((page + 1).toString()).apply { textSizeOf(R.dimen.text_headline) }

    private fun text(shown: String) = TextView(context).apply {
        text = shown
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
    }

    private fun controls(page: Int, pages: Int): ViewGroup = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        val across = cell?.coerceAtMost(CONTROLS * context.dp(WIDEST_DP)) ?: ViewGroup.LayoutParams.WRAP_CONTENT
        layoutParams = LinearLayout.LayoutParams(across, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = context.dp(CONTROLS_TOP_DP) }
        // In the grid the page before can be a line up: no left or right.
        val inRow = cell == null
        if (page > 0) {
            val name = if (inRow) R.string.move_page_left else R.string.a11y_move_earlier
            addView(button("◀", name) { host.movePage(page, page - 1) })
        }
        addView(star(page))
        if (pages > 1) addView(button("✕", R.string.remove_page) { host.removePage(page) })
        if (page < pages - 1) {
            val name = if (inRow) R.string.move_page_right else R.string.a11y_move_later
            addView(button("▶", name) { host.movePage(page, page + 1) })
        }
    }

    private fun star(page: Int): View {
        val home = page == host.defaultPage()
        return button(if (home) "★" else "☆", R.string.set_default_page) { host.setDefaultPage(page) }.apply {
            if (home) {
                setTextColor(host.accentColor())
                // The filled star, in words: this one is the home page.
                ViewCompat.setStateDescription(this, context.getString(R.string.edit_home_page))
            }
        }
    }

    private fun button(glyph: String, name: Int, action: () -> Unit): TextView = glyphText(context, glyph).apply {
        contentDescription = context.getString(name)
        background = PressScale.ripple(Color.WHITE, context.dp(RIPPLE_CORNER_DP).toFloat())
        PressScale.attach(this)
        if (cell != null) {
            // The grid's share its column's width.
            setPadding(0, paddingTop, 0, paddingBottom)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        onTap(this, true, action)
    }

    companion object {
        // Between one page and the next.
        const val GAP_DP = 12
        private const val PLUS_SP = 32f
        private const val GLYPH_SP = 16f
        private const val GLYPH_SIDE_DP = 10
        private const val GLYPH_TOP_DP = 6
        private const val CONTROLS_TOP_DP = 6
        private const val RIPPLE_CORNER_DP = 12
        private const val CONTROLS = 4
        private const val WIDEST_DP = 48

        // The least width the grid's controls need, and their height with
        // the space over them, at the font size set on the phone.
        fun controlsSize(context: Context): Size {
            val all = glyphText(context, "◀★☆✕▶")
            all.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
            return Size(all.measuredWidth, all.measuredHeight + context.dp(CONTROLS_TOP_DP))
        }

        private fun glyphText(context: Context, glyph: String) = TextView(context).apply {
            text = glyph
            maxLines = 1
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, GLYPH_SP)
            val side = context.dp(GLYPH_SIDE_DP)
            val top = context.dp(GLYPH_TOP_DP)
            setPadding(side, top, side, top)
        }
    }
}
