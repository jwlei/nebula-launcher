package com.supernova.launcher.ui.settings

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan

// Nebula: an option of a choice menu (ChoiceMenu) with a note under its
// name, smaller and in the muted colour (PickerLook.muted): what the option
// is or does, where the name alone doesn't say.
internal object NotedOption {

    // The note against the name.
    private const val NOTE_SIZE = 0.8f

    fun of(name: CharSequence, note: CharSequence, muted: Int): CharSequence =
        SpannableStringBuilder(name).append('\n').apply {
            val start = length
            append(note)
            setSpan(RelativeSizeSpan(NOTE_SIZE), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(muted), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
}
