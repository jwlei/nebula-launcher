package com.jwlei.nebula.onboarding

import android.annotation.SuppressLint
import android.content.Context
import android.text.TextPaint
import android.util.AttributeSet
import android.util.TypedValue
import android.widget.TextView

// Nebula: a tile's text that never breaks inside a word. At a large font
// size Android cuts a word wider than its tile ("Origina / l", "A / a"). The
// text is drawn smaller instead, down to half its size, which at the largest
// font setting is the size it has at the usual one.
@SuppressLint("AppCompatCustomView")
internal class WordFitText @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : TextView(context, attrs) {

    // A layout's own size is the full one (menu_item rows in Settings).
    private var full = if (attrs == null) 0f else textSize
    private val ruler = TextPaint()

    // In sp, as TextView.setTextSize: the size it has where the words fit.
    fun setFullSize(sp: Float) {
        textSize = sp
        full = textSize
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val room = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        if (full > 0f && MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED) {
            ruler.set(paint)
            val words = text.split(SPACES)
            val size = fitted(full, room) { at ->
                ruler.textSize = at
                words.maxOfOrNull { ruler.measureText(it) } ?: 0f
            }
            // Only when it changes: setting a size asks for another layout,
            // and asking on every measure would never settle.
            if (size != textSize) setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    companion object {
        private val SPACES = Regex("\\s+")
        private const val LEAST = 0.5f
        private const val TRIES = 8

        // The largest size, from `full` down to half of it, at which the
        // widest word (`widthAt` a size) fits in `room`. Measured again at
        // each size tried: letters sit on whole pixels, so one sum from the
        // full size left the last letter on a line of its own.
        fun fitted(full: Float, room: Int, widthAt: (Float) -> Float): Float {
            val least = full * LEAST
            var size = full
            var width = widthAt(size)
            var tries = TRIES
            while (width > room && size > least && tries > 0) {
                size = minOf(size - 1f, size * room / width).coerceAtLeast(least)
                width = widthAt(size)
                tries--
            }
            return size
        }
    }
}
