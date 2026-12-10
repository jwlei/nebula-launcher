package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

// The pieces Search by index (IndexSearchDialog) is built from: rows of
// square letter tiles, rows of app cells, and the header's text and buttons,
// coloured from the drawer's surface so they read on the dark fade the panel
// sits on.
internal class IndexSearchViews(private val context: Context, private val textColor: Int, private val tile: Int) {

    // A row of equal cells, gap apart, the last row's spare cells left empty
    // so every column lines up.
    fun rows(cells: List<View>, columns: Int, cellHeight: Int): List<LinearLayout> =
        cells.chunked(columns).map { chunk ->
            LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                chunk.forEachIndexed { i, cell ->
                    addView(cell, LinearLayout.LayoutParams(0, cellHeight, 1f).apply {
                        if (i > 0) marginStart = context.dp(GAP_DP)
                    })
                }
                repeat(columns - chunk.size) {
                    addView(View(context), LinearLayout.LayoutParams(0, cellHeight, 1f).apply {
                        marginStart = context.dp(GAP_DP)
                    })
                }
            }
        }

    fun letterTile(key: String, onTap: () -> Unit): TextView = TextView(context).apply {
        this.text = key
        gravity = Gravity.CENTER
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, TILE_TEXT_SP)
        background = GradientDrawable().apply {
            cornerRadius = context.dp(TILE_RADIUS_DP.toFloat())
            setColor(tile)
        }
        contentDescription = key
        setOnClickListener { onTap() }
    }

    fun appCell(label: String, icon: Drawable?, iconPx: Int, onTap: (View) -> Unit): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(ImageView(context).apply { setImageDrawable(icon) }, LinearLayout.LayoutParams(iconPx, iconPx))
            addView(
                TextView(context).apply {
                    this.text = label
                    gravity = Gravity.CENTER
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(textColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, LABEL_SP)
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { topMargin = context.dp(LABEL_GAP_DP) }
            )
            setOnClickListener { onTap(this) }
        }

    fun title(sizeSp: Float): TextView = TextView(context).apply {
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }

    fun button(icon: Int, description: String, onTap: () -> Unit): ImageView = ImageView(context).apply {
        setImageResource(icon)
        imageTintList = android.content.res.ColorStateList.valueOf(textColor)
        contentDescription = description
        scaleType = ImageView.ScaleType.CENTER
        setOnClickListener { onTap() }
    }

    // The fade under the panel: clear at the top of the screen, the
    // drawer's surface at the bottom, so the tiles read on any wallpaper.
    fun fade(surface: Int): Drawable = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(surface and RGB, surface and RGB, (FADE_ALPHA shl ALPHA_SHIFT) or (surface and RGB))
    )

    // A scroll view no taller than the room the panel has.
    class CappedScroll(context: Context) : ScrollView(context) {
        var maxHeight = Int.MAX_VALUE

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST))
        }
    }

    companion object {
        const val GAP_DP = 12
        const val TILE_RADIUS_DP = 14
        const val TILE_TEXT_SP = 20f
        const val LABEL_SP = 13f
        const val LABEL_GAP_DP = 6
        const val FADE_ALPHA = 0xE6
        const val ALPHA_SHIFT = 24
        const val RGB = 0xFFFFFF
    }
}
