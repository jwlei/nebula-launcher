package com.supernova.launcher.ui.settings

import android.os.Build
import android.text.TextPaint
import android.util.TypedValue
import android.widget.TextView
import androidx.core.widget.addTextChangedListener
import com.supernova.launcher.onboarding.WordFitText

// Nebula (C1): a title that is never cut. Autosize first: one line, as small
// as its autosize goes; a second line only for a title that still doesn't
// fit, so a long name ("Folders · Work apps") wraps rather than ends in "...".
internal object TitleFit {

    fun watch(view: TextView) {
        view.addTextChangedListener(afterTextChanged = { view.maxLines = 1 })
        // Nebula: after every layout, not once: a sheet's title is laid out
        // again narrower when the buttons beside it come in.
        view.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> view.post { wrapIfCut(view) } }
    }

    private fun wrapIfCut(view: TextView) {
        val layout = view.layout ?: return
        if (layout.lineCount == 0) return
        // The last line the view has room for: on Android 9 the layout can hold
        // more lines than that, the rest out of sight.
        val shownEnd = layout.getLineEnd(minOf(layout.lineCount, view.maxLines) - 1)
        if (cut(layout.getEllipsisCount(0), shownEnd, view.text.length) &&
            !shrunk(view) && view.maxLines != 2
        ) {
            view.maxLines = 2
        }
    }

    // Whether the title shows less than its text: ended in "...", or, on
    // Android 9, broken off at a word with no "..." at all ("Home screen
    // search" for "Home screen search bar": the rest on a line below the
    // view's one).
    fun cut(ellipsized: Int, shownEnd: Int, length: Int): Boolean = ellipsized > 0 || shownEnd < length

    // Android 9's autosize never shrinks a one-line text (it measures with
    // the line limit, so every size fits): the size is found here instead,
    // down to the autosize's least. False where that isn't the case or the
    // title doesn't fit even then.
    private fun shrunk(view: TextView): Boolean {
        val autosized = view.autoSizeTextType != TextView.AUTO_SIZE_TEXT_TYPE_NONE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q || !autosized) return false
        val room = view.width - view.totalPaddingLeft - view.totalPaddingRight
        val text = view.text.toString()
        val ruler = TextPaint(view.paint)
        val size = WordFitText.fitted(view.textSize, room) { at ->
            ruler.textSize = at
            ruler.measureText(text)
        }
        ruler.textSize = size
        val fits = size >= view.autoSizeMinTextSize && ruler.measureText(text) <= room
        if (fits) {
            view.setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE)
            view.setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
        }
        return fits
    }
}
