package com.jwlei.nebula.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.Size
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.AppCompatImageButton
import androidx.core.view.ViewCompat
import androidx.core.widget.TextViewCompat
import com.jwlei.nebula.AppFormat
import com.jwlei.nebula.R

// What stands in Desktop previews: each page's column, its picture over its
// number and, Nebula, the three dots that open its menu.
internal class PagePreviewTiles(
    private val context: Context,
    private val host: DesktopPreviewsOverlay.Host,
    private val wallpaper: PreviewWallpaper,
    private val shape: PagePreviewShape,
    // The grid's columns; null in the row, where a column is as wide as
    // what is in it.
    private val cell: PreviewCell?,
    // Runs a page's action while it may.
    private val act: (action: () -> Unit) -> Unit
) {
    private val accent = host.accentColor()

    // No bitmap: a page the pager had let go, numbered until it is bound
    // (DesktopPreviewsOverlay.rebuild).
    fun page(page: Int, bitmap: Bitmap?, open: () -> Unit): ViewGroup {
        val pages = host.pageCount()
        val home = page == host.defaultPage()
        val current = page == host.currentPage()
        val actions = PreviewPageAction.of(page, pages, host.defaultPage())
        val picture = PagePictureView(context, shape, accent, wallpaper).apply {
            layoutParams = LinearLayout.LayoutParams(shape.width, shape.height)
            addView(
                bitmap?.let(::image) ?: number(page),
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            )
            inView = current
            contentDescription = context.getString(R.string.page_desc, page + 1, pages)
            // The house on its number, in words.
            if (home) ViewCompat.setStateDescription(this, context.getString(R.string.edit_home_page))
            setOnClickListener { act(open) }
            actions.forEach { action ->
                ViewCompat.addAccessibilityAction(this, context.getString(action.label)) { _, _ ->
                    act { action.run(page, host) }
                    true
                }
            }
        }
        return column().apply {
            addView(picture)
            addView(controls(page, home, current, actions))
        }
    }

    // The grid's columns touch, with the gap inside them.
    private fun column(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        // A second finger is the picture's too (PagePreviewDrag).
        isMotionEventSplittingEnabled = false
        // The ring lies round the picture, past the column's left and top
        // edges: a padding, set below, would cut it there.
        clipChildren = false
        clipToPadding = false
        setPadding(0, 0, 0, context.dp(UNDER_DP))
        layoutParams = if (cell == null) {
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = context.dp(ROW_GAP_DP - PAST_DP) }
        } else {
            GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.TOP),
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.START)
            ).apply {
                width = cell.width
                // Left unset they are not zero, and a drag reads them.
                setMargins(0, 0, 0, 0)
            }
        }
    }

    private fun image(bitmap: Bitmap): View = ImageView(context).apply {
        scaleType = ImageView.ScaleType.FIT_XY
        setImageBitmap(bitmap)
    }

    private fun number(page: Int): View = TextView(context).apply {
        text = AppFormat.number(context, page + 1)
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        textSizeOf(R.dimen.text_headline)
    }

    private fun controls(page: Int, home: Boolean, current: Boolean, actions: List<PreviewPageAction>): View =
        LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = context.dp(MORE_DP)
            // The dots' room to touch goes a little past the picture's edge.
            val across = (cell?.let { it.width - it.gap } ?: shape.width) + context.dp(PAST_DP)
            layoutParams = LinearLayout.LayoutParams(across, ViewGroup.LayoutParams.WRAP_CONTENT)
            addView(chip(context, page, home).apply { if (current) fill(accent) })
            addView(Space(context), LinearLayout.LayoutParams(0, 0, 1f))
            // Each of them changes the pages, so there is no menu with none to show.
            if (actions.isNotEmpty() && !(host.locked && host.hidesLocked)) addView(more(page, actions))
        }

    private fun TextView.fill(color: Int) {
        val ink = PressScale.contrast(color)
        (background as GradientDrawable).setColor(color)
        setTextColor(ink)
        TextViewCompat.setCompoundDrawableTintList(this, ColorStateList.valueOf(ink))
    }

    private fun more(page: Int, actions: List<PreviewPageAction>): View = AppCompatImageButton(context).apply {
        setImageResource(R.drawable.ic_more_vert)
        imageTintList = ColorStateList.valueOf(Color.WHITE)
        scaleType = ImageView.ScaleType.CENTER
        setPadding(0, 0, 0, 0)
        contentDescription = context.getString(R.string.previews_more, page + 1)
        background = PressScale.ripple(Color.WHITE, context.dp(MORE_DP) / 2f)
        PressScale.attach(this)
        layoutParams = LinearLayout.LayoutParams(context.dp(MORE_DP), context.dp(MORE_DP))
        setOnClickListener { button ->
            act {
                host.home.showMenu(button) { menu ->
                    actions.forEach { action ->
                        val label = context.getString(action.label)
                        val run = { act { action.run(page, host, fromMenu = true) } }
                        val row = if (action == PreviewPageAction.REMOVE) {
                            val again = context.getString(R.string.remove_again)
                            menu.addConfirmRow(label, again, action.icon, { host.locked }, run)
                        } else {
                            menu.addRow(label, action.icon, onClick = run)
                        }
                        if (host.locked) menu.markLocked(row)
                    }
                }
            }
        }
    }

    companion object {
        private const val ROW_GAP_DP = 18
        private const val UNDER_DP = 4
        private const val MORE_DP = 48
        private const val PAST_DP = 4
        private const val CHIP_HEIGHT_DP = 26
        private const val CHIP_WIDTH_DP = 28
        private const val CHIP_SIDE_DP = 10
        private const val CHIP_TOP_DP = 3
        private const val CHIP_SP = 14f
        private const val CHIP_FILL = 0x29FFFFFF
        private const val HOUSE_DP = 15

        // The least width the controls need under a picture, and their
        // height with the space under them, at the phone's font size.
        fun controlsSize(context: Context, pages: Int): Size {
            val widest = chip(context, pages - 1, home = true)
            widest.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
            return Size(
                widest.measuredWidth + context.dp(MORE_DP - PAST_DP),
                maxOf(widest.measuredHeight, context.dp(MORE_DP)) + context.dp(UNDER_DP)
            )
        }

        // The page's number, which its picture says to a screen reader.
        private fun chip(context: Context, page: Int, home: Boolean) = TextView(context).apply {
            text = AppFormat.number(context, page + 1)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, CHIP_SP)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            maxLines = 1
            includeFontPadding = false
            minWidth = context.dp(CHIP_WIDTH_DP)
            minHeight = context.dp(CHIP_HEIGHT_DP)
            val side = context.dp(CHIP_SIDE_DP)
            val top = context.dp(CHIP_TOP_DP)
            setPadding(side, top, side, top)
            background = GradientDrawable().apply {
                setColor(CHIP_FILL)
                // A pill, however large the font makes it.
                cornerRadius = context.dp(MORE_DP).toFloat()
            }
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            if (!home) return@apply
            val house = AppCompatResources.getDrawable(context, R.drawable.ic_home_house)?.mutate()
            house?.setBounds(0, 0, context.dp(HOUSE_DP), context.dp(HOUSE_DP))
            setCompoundDrawablesRelative(house, null, null, null)
            compoundDrawablePadding = context.dp(UNDER_DP)
        }
    }
}

// A column of the grid: its width, and the part of it that is the gap after it.
internal class PreviewCell(val width: Int, val gap: Int)
