package com.jwlei.nebula.ui.settings

import android.content.Context
import android.graphics.text.LineBreakConfig
import android.os.Build
import android.text.StaticLayout
import android.util.AttributeSet
import android.view.View
import androidx.annotation.RequiresApi
import androidx.appcompat.widget.AppCompatTextView

// Nebula: the note under a bar. One that changes as the bar is dragged
// (Slider.noteAt) keeps the height of the tallest text it can have, so the
// rows below stay where they are.
internal class BarNote @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : AppCompatTextView(context, attrs) {

    private var others = emptyList<CharSequence>()

    // others: what else it can say while its bar moves.
    fun say(note: CharSequence?, others: List<CharSequence> = this.others) {
        if (others != this.others) {
            this.others = others
            requestLayout()
        }
        text = note
        visibility = when {
            note != null -> View.VISIBLE
            others.isNotEmpty() -> View.INVISIBLE
            else -> View.GONE
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val room = measuredWidth - paddingLeft - paddingRight
        if (others.isEmpty() || room <= 0) return
        val tallest = others.maxOf { heightOf(it, room) } + paddingTop + paddingBottom
        if (tallest > measuredHeight) setMeasuredDimension(measuredWidth, tallest)
    }

    private fun heightOf(note: CharSequence, room: Int): Int =
        StaticLayout.Builder.obtain(note, 0, note.length, paint, room)
            .setLineSpacing(lineSpacingExtra, lineSpacingMultiplier)
            .setIncludePad(includeFontPadding)
            .setBreakStrategy(breakStrategy)
            .setHyphenationFrequency(hyphenationFrequency)
            .apply { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setLineBreakConfig(lineBreaks()) }
            .build().height

    // As the theme has the view break Japanese (Widget.Nebula.TextView).
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun lineBreaks(): LineBreakConfig = LineBreakConfig.Builder()
        .setLineBreakStyle(lineBreakStyle)
        .setLineBreakWordStyle(lineBreakWordStyle)
        .build()

    companion object {
        // What a bar's note says at either end of it, which is all it can
        // say; none for one that stays as it is.
        fun texts(item: SettingItem.Slider, prefs: com.jwlei.nebula.data.LauncherPrefs): List<CharSequence> =
            item.noteAt?.let { at ->
                listOfNotNull(at(prefs, item.minFor(prefs)), at(prefs, item.maxFor(prefs)))
            }.orEmpty()
    }
}
