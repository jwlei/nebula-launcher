package com.supernova.launcher

import android.content.Context
import android.content.res.Configuration
import android.text.Layout
import android.widget.TextView
import androidx.appcompat.app.AppCompatDialog
import java.util.Locale

// Nebula (#38): what the tests of texts in every language share (TextFitTest,
// ButtonRoomTest).

internal val FONT_SCALES = listOf(1f, 1.3f)

// Two of the usual screens: sizes round differently on each.
internal val DENSITIES = listOf(420, 480)

// Around the rows of a Settings list (SettingsGroupDecoration).
internal const val GUTTER_DP = 8

internal const val FIRST_CJK = '\u2E80'

// An AppCompat dialog's, never shown: its inflater makes the buttons
// Material ones, as an activity's does.
internal fun contextIn(base: Context, tag: String, scale: Float, dpi: Int): Context {
    val config = Configuration(base.resources.configuration).apply {
        setLocale(Locale.forLanguageTag(tag))
        fontScale = scale
        densityDpi = dpi
    }
    val dialog = AppCompatDialog(base.createConfigurationContext(config), R.style.Theme_Supernova)
    dialog.create()
    return dialog.layoutInflater.context
}

internal fun cut(view: TextView): Boolean {
    val layout = view.layout ?: return true
    val room = view.height - view.compoundPaddingTop - view.compoundPaddingBottom
    val lines = 0 until layout.lineCount
    return layout.height > room || lines.any { layout.getEllipsisCount(it) > 0 || breaksWord(layout, it) }
}

// A line that ends inside a word; Japanese and Chinese break anywhere.
private fun breaksWord(layout: Layout, line: Int): Boolean {
    val end = layout.getLineEnd(line)
    if (end !in 1 until layout.text.length) return false
    return listOf(layout.text[end - 1], layout.text[end]).all { it.isLetter() && it < FIRST_CJK }
}
