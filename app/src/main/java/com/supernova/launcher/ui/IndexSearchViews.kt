package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.theme.PlateContrast
import com.supernova.launcher.ui.theme.MaterialOverrides
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.ThemedColors
import com.supernova.launcher.ui.theme.inMode

// The pieces Search by index (IndexSearchPanel) is built from: rows of
// letter tiles (their style, shape and size from the settings), and the header's text and buttons, in the drawer's
// text colour and label font. gap: between two tiles of a row, in px.
internal class IndexSearchViews(
    private val context: Context,
    private val textColor: Int,
    private val font: Typeface,
    private val gap: Int
) {

    // A row of equal cells, gap apart, the last row's spare cells left empty
    // so every column lines up.
    fun rows(cells: List<View>, columns: Int, cellHeight: Int): List<LinearLayout> =
        cells.chunked(columns).map { chunk ->
            LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                clipChildren = false
                chunk.forEachIndexed { i, cell ->
                    addView(cell, LinearLayout.LayoutParams(0, cellHeight, 1f).apply {
                        if (i > 0) marginStart = gap
                    })
                }
                repeat(columns - chunk.size) {
                    addView(View(context), LinearLayout.LayoutParams(0, cellHeight, 1f).apply {
                        marginStart = gap
                    })
                }
            }
        }

    // Square cells: width, less the gaps, shared by the columns.
    fun cellSize(width: Int, columns: Int): Int = (width - gap * (columns - 1)) / columns

    // A letter's tile, side px square, centred in its cell: on a plate of its
    // own colour (FILLED), in an outline of the panel's text colour
    // (OUTLINED), or the letter alone (PLAIN). Its letter grows with it.
    fun letterTile(
        key: String,
        side: Int,
        look: TileLook,
        onTap: () -> Unit
    ): View {
        val style = look.style
        val letter = TextView(context).apply {
            this.text = key
            gravity = Gravity.CENTER
            setTextColor(if (style == IndexTileStyle.FILLED) look.text else textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, side * TEXT_SHARE)
            typeface = font
            background = tileBackground(side, look)
            if (style == IndexTileStyle.FILLED) look.blurs(this)
            contentDescription = key
            setOnClickListener { onTap() }
            // A tile casts its shadow from its outline; the letter alone
            // casts one from its glyph.
            if (look.shadow && style == IndexTileStyle.PLAIN) {
                setShadowLayer(context.dp(TEXT_SHADOW_DP), 0f, context.dp(1f), SHADOW_COLOR)
            } else if (look.shadow) {
                elevation = context.dp(ELEVATION_DP)
            }
        }
        return FrameLayout(context).apply {
            // The shadow falls past the cell.
            clipChildren = false
            addView(letter, FrameLayout.LayoutParams(side, side, Gravity.CENTER))
        }
    }

    private fun tileBackground(side: Int, look: TileLook): GradientDrawable? {
        val style = look.style
        if (style == IndexTileStyle.PLAIN) return null
        return GradientDrawable().apply {
            cornerRadius = when (look.shape) {
                IndexTileShape.ROUNDED -> side * ROUNDED_SHARE
                IndexTileShape.CIRCLE -> side / 2f
                IndexTileShape.SQUARE -> 0f
            }
            if (style == IndexTileStyle.FILLED) {
                setColor(look.fill)
            } else {
                setColor(android.graphics.Color.TRANSPARENT)
                val width = context.dp(OUTLINE_DP).toInt().coerceAtLeast(1)
                setStroke(width, (OUTLINE_ALPHA shl ALPHA_SHIFT) or (textColor and RGB))
            }
        }
    }

    fun title(sizeSp: Float): TextView = TextView(context).apply {
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        typeface = Typeface.create(font, Typeface.BOLD)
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

    // How the letter tiles look, as Settings sets them. blur: how much, so
    // that a look with another is another; blurs: puts it on a tile.
    data class TileLook(
        val style: IndexTileStyle,
        val shape: IndexTileShape,
        val shadow: Boolean,
        val fill: Int,
        val text: Int,
        val blur: Int
    ) {
        var blurs: (View) -> Unit = { Backdrop.apply(it, SurfaceId.INDEX_TILE) }

        companion object {
            fun of(context: Context, prefs: LauncherPrefs): TileLook {
                val styles = Styles.resolve(context, prefs)
                val plate = styles.of(SurfaceId.INDEX_TILE)
                // A colour someone picked stays as picked.
                val picked = !MaterialOverrides.worn(
                    StyleConfig.decode(prefs.styleConfig), SurfaceId.INDEX_TILE
                ).inMode(ThemedColors.isNight(context)).surface.isDefault
                val fill = if (picked) {
                    plate.surface
                } else {
                    PlateContrast.standOut(plate.surface, plate.text, styles.of(SurfaceId.INDEX).surface)
                }
                return TileLook(
                    prefs.indexTileStyle, prefs.indexTileShape, prefs.indexTileShadow,
                    fill, plate.text, BackdropStrength.of(prefs, SurfaceId.INDEX_TILE)
                )
            }
        }
    }

    // A scroll view no taller than the room the panel has.
    class CappedScroll(context: Context) : ScrollView(context) {
        var maxHeight = Int.MAX_VALUE

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST))
        }
    }

    companion object {
        // The panel's title: whole beside the drawer button, with a large
        // system font too.
        const val TITLE_SP = 22f

        // At the default size (five columns, about 60dp), 14dp corners and
        // a 20sp letter, as the tiles had before they could be resized.
        const val ROUNDED_SHARE = 0.23f
        const val TEXT_SHARE = 0.38f
        const val OUTLINE_DP = 1.5f
        const val OUTLINE_ALPHA = 0x66
        const val ELEVATION_DP = 4f
        const val TEXT_SHADOW_DP = 3f
        const val SHADOW_COLOR = 0x66000000
        const val ALPHA_SHIFT = 24
        const val RGB = 0xFFFFFF
    }
}
