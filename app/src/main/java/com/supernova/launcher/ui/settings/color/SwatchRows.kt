package com.supernova.launcher.ui.settings.color

import android.content.Context
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.view.children
import androidx.core.view.doOnLayout
import com.supernova.launcher.R
import com.supernova.launcher.ui.PressScale
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.GradientDirection

// Nebula: the Palette tab's rows of swatches as views (PaletteSwatches), each
// scrolling sideways, the picked swatch ringed. A pick moves the ring; rows
// made again stand where the ones before them were scrolled to.
internal class SwatchRows(private val context: Context) {

    // The rows on the page by what they hold, and how far each was scrolled.
    private val rows = LinkedHashMap<String, HorizontalScrollView>()
    private val places = HashMap<String, Int>()
    private val shown = ArrayList<Pair<PaletteSwatches.Swatch, ImageView>>()

    // The page is about to be emptied, for rows made again.
    fun startOver() {
        rows.forEach { (key, row) -> if (row.isLaidOut) places[key] = row.scrollX }
        rows.clear()
        shown.clear()
    }

    fun row(key: String, swatches: List<PaletteSwatches.Swatch>): View {
        val size = context.dp(SWATCH_DP)
        val line = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, context.dp(ROW_PAD_DP), 0, context.dp(ROW_PAD_DP))
        }
        swatches.forEach { swatch ->
            line.addView(view(swatch), LinearLayout.LayoutParams(size, size).apply {
                marginEnd = context.dp(SWATCH_GAP_DP)
            })
        }
        val row = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(line)
        }
        places[key]?.let { place -> row.doOnLayout { row.scrollTo(place, 0) } }
        rows[key] = row
        return row
    }

    // The ring goes to the swatches picked now.
    fun markPicked() = shown.forEach { (swatch, view) ->
        val selected = swatch.selected()
        if (view.isSelected != selected) dress(view, swatch, selected)
    }

    // Each row with the picked swatch in it scrolls to it.
    fun revealPicked() = rows.values.forEach { row -> row.doOnLayout { reveal(row) } }

    // The row alone is asked: asked of the swatch itself, the whole sheet
    // would scroll to it.
    private fun reveal(row: HorizontalScrollView) {
        val line = row.getChildAt(0) as LinearLayout
        val picked = line.children.firstOrNull { it.isSelected } ?: return
        row.requestChildRectangleOnScreen(line, Rect(picked.left, picked.top, picked.right, picked.bottom), true)
    }

    private fun view(swatch: PaletteSwatches.Swatch): ImageView = ImageView(context).apply {
        contentDescription = swatch.name
        if (swatch.ends != null) {
            setImageResource(R.drawable.ic_swatch_gradient_mark)
            scaleType = ImageView.ScaleType.FIT_XY
        }
        dress(this, swatch, swatch.selected())
        foreground = PressScale.ripple(PressScale.contrast(swatch.color), context.dp(SWATCH_RADIUS_DP).toFloat())
        PressScale.attach(this)
        setOnClickListener { swatch.pick() }
        shown += swatch to this
    }

    // The picked swatch wears a ring round it, a gap from its colour, in
    // the text's colour so it reads on any page; the rest a hairline.
    private fun dress(view: ImageView, swatch: PaletteSwatches.Swatch, selected: Boolean) {
        val radius = context.dp(SWATCH_RADIUS_DP).toFloat()
        val fill = GradientDrawable().apply {
            cornerRadius = radius
            val ends = swatch.ends
            if (ends != null) {
                orientation = GradientDirection.orientation(swatch.direction)
                colors = ends
            } else {
                setColor(swatch.color)
            }
            setStroke(context.dp(1), context.getColor(R.color.settingsDivider))
        }
        view.isSelected = selected
        view.background = if (selected) {
            val inset = context.dp(RING_INSET_DP)
            fill.cornerRadius = radius - inset
            val ring = GradientDrawable().apply {
                cornerRadius = radius
                setStroke(context.dp(RING_DP), context.getColor(R.color.textPrimary))
            }
            LayerDrawable(arrayOf(ring, fill)).apply { setLayerInset(1, inset, inset, inset, inset) }
        } else {
            fill
        }
    }

    private companion object {
        const val RING_DP = 2
        const val RING_INSET_DP = 5
        const val SWATCH_DP = 34
        const val SWATCH_RADIUS_DP = 9
        const val SWATCH_GAP_DP = 8
        const val ROW_PAD_DP = 4
    }
}
