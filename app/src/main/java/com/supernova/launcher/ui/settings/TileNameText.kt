package com.supernova.launcher.ui.settings

import android.content.Context
import android.text.TextPaint
import android.util.AttributeSet
import android.util.TypedValue
import androidx.appcompat.widget.AppCompatTextView
import kotlin.math.ceil

// Nebula: the name under a tile of PictureTiles, on two lines at most and never
// broken inside a word: "Automatisk rutenett (2 × 2 eller 3 × 3)" needs three
// at the usual size, others do at a large font. Such a name is drawn smaller,
// down to half its size, in the room the two lines have at the full one, so the
// tiles of a row stay one height.
internal class TileNameText @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : AppCompatTextView(context, attrs) {

    private val full = textSize
    private val ruler = TextPaint()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val room = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        ruler.set(paint)
        val size = fitted(full, room, text.split(' ')) { word, at ->
            ruler.textSize = at
            ruler.measureText(word)
        }
        // Only a change: setting it asks for another layout.
        if (size != textSize) setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        setMeasuredDimension(measuredWidth, ceil(measuredHeight * full / size).toInt())
    }

    companion object {
        private const val LINES = 2
        private const val LEAST = 0.5f
        private const val STEP = 0.05f

        // "3 × 3" stays on one line, in every language.
        fun unbroken(name: String): String = name.replace(" × ", "\u00A0×\u00A0")

        // The largest size, down to half of full, at which the words take two
        // lines of room at most; widthOf a word at a size.
        fun fitted(full: Float, room: Int, words: List<String>, widthOf: (String, Float) -> Float): Float {
            var share = 1f
            while (share > LEAST && lines(room, words) { widthOf(it, full * share) } > LINES) share -= STEP
            return full * share
        }

        // As a text breaks: a word goes on the next line where it doesn't fit.
        // One wider than a line takes too many.
        private fun lines(room: Int, words: List<String>, width: (String) -> Float): Int {
            val space = width(" ")
            var lines = 1
            var taken = 0f
            for (word in words) {
                val wide = width(word)
                if (wide > room) return LINES + 1
                val after = if (taken == 0f) wide else taken + space + wide
                if (after > room) lines++
                taken = if (after > room) wide else after
            }
            return lines
        }
    }
}
