package com.supernova.launcher.ui.theme

import android.graphics.Canvas
import android.graphics.RectF
import android.view.View
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R

// Nebula: the open drawer on its small picture (SurfaceSampleView), as its
// own preview has it: the search field, a row of apps with their names, and
// the tabs, the first one chosen. Words and tabs in the look's text colour,
// the chosen tab on its accent.
internal class DrawerSamplePicture(
    private val view: View,
    private val marks: SampleMarks,
    private val icons: PresetSampleIcons,
    private val plate: SamplePainter.Plate
) {
    private val apps = view.resources.getStringArray(R.array.sample_apps)
    private val tabs = view.resources.getStringArray(R.array.sample_tabs)
    private val search = view.context.getString(R.string.drawer_search_hint)
    private val text = plate.resolved.text
    private val names = SampleMarks.Ink(text, DrawerSampleLayout.NAME_DP)
    private val hint = SampleMarks.Ink(ColorUtils.setAlphaComponent(text, HINT_ALPHA), WORD_DP)
    private val chosen = SampleMarks.Ink(text, WORD_DP)
    private val others = SampleMarks.Ink(ColorUtils.setAlphaComponent(text, OTHER_ALPHA), WORD_DP)
    private val spot = RectF()
    private var layout: DrawerSampleLayout? = null

    // The plate has its place: lay the parts out on it.
    fun sized() {
        val area = plate.area
        val density = view.resources.displayMetrics.density
        layout = DrawerSampleLayout(Box(area.left, area.top, area.right, area.bottom), density)
    }

    fun draw(canvas: Canvas) {
        val parts = layout ?: return
        field(canvas, parts.field)
        parts.apps.forEachIndexed { at, app ->
            spot.set(app.left, app.top, app.right, app.bottom)
            icons.icon(canvas, spot, at)
            marks.centred(canvas, apps[at % apps.size], app.centerX, parts.namesY, names)
        }
        tabs(canvas, parts.tabs)
    }

    // The drawer's search field is a surface of its own: here only a faint
    // plate in the text colour, so it reads on any background.
    private fun field(canvas: Canvas, at: Box) {
        spot.set(at.left, at.top, at.right, at.bottom)
        marks.chip(canvas, spot, PILL, ColorUtils.setAlphaComponent(text, FIELD_ALPHA))
        marks.lens(canvas, at.left + at.height / 2, at.centerY, text)
        marks.word(canvas, search, at.left + at.height, at.centerY, hint)
    }

    private fun tabs(canvas: Canvas, row: Box) {
        val pad = TAB_PAD_DP * view.resources.displayMetrics.density
        var left = row.left
        tabs.forEachIndexed { at, tab ->
            val ink = if (at == 0) chosen else others
            val width = marks.width(tab, ink) + 2 * pad
            if (at == 0) {
                spot.set(left, row.top, left + width, row.bottom)
                marks.chip(canvas, spot, PILL, ColorUtils.setAlphaComponent(plate.resolved.accent, CHIP_ALPHA))
            }
            marks.word(canvas, tab, left + pad, row.centerY, ink)
            left += width
        }
    }

    private companion object {
        const val WORD_DP = 9.5f
        const val HINT_ALPHA = 0x99
        const val OTHER_ALPHA = 0xB3
        const val FIELD_ALPHA = 0x26
        const val CHIP_ALPHA = 0x73
        const val TAB_PAD_DP = 8f
        // More than any of them is tall: a pill.
        const val PILL = 100f
    }
}
