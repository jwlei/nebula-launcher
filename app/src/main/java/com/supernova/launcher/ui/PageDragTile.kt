package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.createBitmap
import com.supernova.launcher.AppFormat
import com.supernova.launcher.R

// Nebula: a page while edit mode's pages are put in order: its picture, and at
// its top the place it would have if the page in the hand were let go now, as
// pages can look alike. The one in the hand says it in full ("Page 2 of 5").
@SuppressLint("ViewConstructor") // made in code only
internal class PageDragTile private constructor(
    context: Context,
    private val picture: Bitmap?,
    plate: Drawable
) : FrameLayout(context) {

    private val image = picture?.let { ImageView(context).apply { setImageBitmap(it) } }
    private val fill = GradientDrawable().apply {
        setColor(QUIET)
        cornerRadius = context.dp(PILL_DP).toFloat()
    }
    private val label = TextView(context).apply {
        setTextColor(Color.WHITE)
        textSizeOf(R.dimen.text_body)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        gravity = Gravity.CENTER
        maxLines = 1
        minWidth = context.dp(PILL_DP)
        minHeight = context.dp(PILL_DP)
        setPaddingRelative(context.dp(SIDE_DP), 0, context.dp(SIDE_DP), 0)
        background = fill
    }

    init {
        // A screen reader moves a page by its menu in the page overview.
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        background = plate
        image?.let { addView(it, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)) }
        addView(
            label,
            LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                topMargin = context.dp(TOP_DP)
            }
        )
    }

    fun lift(accent: Int) {
        fill.setColor(accent)
        label.setTextColor(PressScale.contrast(accent))
        elevation = context.dp(LIFT_ELEVATION_DP).toFloat()
    }

    fun dim(color: Int) {
        image?.setColorFilter(color)
    }

    fun showPlace(place: Int) {
        label.text = AppFormat.number(context, place + 1)
    }

    fun showPlace(place: Int, count: Int) {
        label.text = context.getString(R.string.page_desc, place + 1, count)
    }

    // Along the page's top to where the screen shows it: a page beside, or one
    // carried off to a side, has its middle out of sight. scrolled: how far
    // what it stands in has gone to the left; screen: that one's width.
    fun keepPlaceInSight(scrolled: Float, screen: Int) {
        val middle = translationX - scrolled + width / 2f
        fun inside(x: Float) = (x - middle) / scaleX + width / 2f
        val side = context.dp(EDGE_DP).toFloat()
        val first = maxOf(side, inside(side))
        val last = minOf(width - side, inside(screen - side)) - label.width
        val centred = (width - label.width) / 2f
        label.translationX = when {
            // No room for all of it in what shows: at the page's nearer end.
            first > last -> if (middle < screen / 2f) width - side - label.width else side
            else -> centred.coerceIn(first, last)
        } - label.left
    }

    fun recycle() {
        picture?.recycle()
    }

    companion object {
        private const val PILL_DP = 32
        private const val SIDE_DP = 12
        private const val TOP_DP = 20
        private const val EDGE_DP = 8
        private const val LIFT_ELEVATION_DP = 8
        private const val PLATE_COLOR = 0x1AFFFFFF

        // Dark enough for the number to read on any page.
        private const val QUIET = 0xB3000000.toInt()

        // source: the page's view, none for one the pager has let go.
        fun of(stage: EditStage, source: View?, context: Context, width: Int, height: Int): PageDragTile {
            val scale = stage.card.scale
            val plate = GradientDrawable().apply {
                setColor(PLATE_COLOR)
                cornerRadius = stage.corner * scale
            }
            val drawn = source?.takeIf { it.width > 0 && it.height > 0 } ?: return PageDragTile(context, null, plate)
            val bitmap = createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1))
            val canvas = Canvas(bitmap)
            canvas.scale(scale, scale)
            stage.drawScreen(canvas, drawn)
            return PageDragTile(context, bitmap, plate)
        }
    }
}
