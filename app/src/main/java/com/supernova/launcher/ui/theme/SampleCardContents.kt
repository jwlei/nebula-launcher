package com.supernova.launcher.ui.theme

import android.graphics.Canvas
import android.graphics.RectF
import android.view.View
import com.supernova.launcher.R

// Nebula: what stands on the plates SurfaceSampleContents leaves to it: a
// feed card (its title over lines of text, its accent), a widget (a clock,
// the time over its date), one of Search by index's letter buttons, the A-Z
// list's letters, and the whole screen with apps on it (the home screen's
// tint, Settings).
internal class SampleCardContents(
    view: View,
    private val painter: SamplePainter,
    private val plate: SamplePainter.Plate,
    private val marks: SampleMarks,
    private val icons: PresetSampleIcons
) {
    private val text = plate.resolved.text
    private val accent = plate.resolved.accent
    private val feed = view.context.getString(R.string.settings_section_feed)
    private val apps = view.resources.getStringArray(R.array.sample_apps)
    private val title = SampleMarks.Ink(text, TITLE_DP)
    private val time = SampleMarks.Ink(text, TIME_DP)
    private val letter = SampleMarks.Ink(text, LETTER_DP)
    private val names = SampleMarks.Ink(text, NAME_DP)
    private val column = SampleMarks.Ink(text, COLUMN_DP)
    private val marked = SampleMarks.Ink(accent, COLUMN_DP)
    private val spot = RectF()

    fun card(canvas: Canvas, surface: SurfaceId) {
        if (surface == SurfaceId.WIDGETS) clock(canvas) else feedCard(canvas)
    }

    // Its title, two lines under it, and a dot in its accent.
    private fun feedCard(canvas: Canvas) {
        val area = plate.area
        val pad = painter.dp(PAD_DP)
        val step = area.height() / (CARD_ROWS + 1)
        marks.word(canvas, feed, area.left + pad, area.top + step, title)
        repeat(CARD_ROWS - 1) { row ->
            val length = area.width() * if (row == 0) LINE_LONG else LINE_SHORT
            painter.line(canvas, area.left + pad, area.top + step * (row + 2), length, text)
        }
        painter.dot(canvas, area.right - pad, area.top + step, DOT_DP, accent)
    }

    // A clock: the time large, its date as a line under it.
    private fun clock(canvas: Canvas) {
        val area = plate.area
        val middle = area.centerY() - painter.dp(DATE_GAP_DP)
        marks.centred(canvas, SAMPLE_TIME, area.centerX(), middle, time)
        val length = area.width() * LINE_SHORT
        painter.line(canvas, area.centerX() - length / 2, middle + painter.dp(TIME_DP / 2 + DATE_GAP_DP), length, text)
    }

    // One letter in the middle of its button.
    fun tile(canvas: Canvas) {
        marks.centred(canvas, SAMPLE_LETTER, plate.area.centerX(), plate.area.centerY(), letter)
    }

    // The letters down the A-Z list's side, one of them in the accent.
    fun letters(canvas: Canvas) {
        val area = plate.area
        val step = area.height() / (COLUMN_LETTERS + 1)
        ALPHABET.take(COLUMN_LETTERS).forEachIndexed { at, char ->
            val ink = if (at == MARKED) marked else column
            marks.centred(canvas, char.toString(), area.centerX(), area.top + step * (at + 1), ink)
        }
    }

    // Two rows of apps over their names, on the whole picture.
    fun screen(canvas: Canvas) {
        val area = plate.area
        val size = painter.dp(ICON_DP)
        val slot = area.width() / COLUMNS
        repeat(COLUMNS * ROWS) { at ->
            val middle = area.left + slot * (at % COLUMNS + HALF)
            val top = area.top + painter.dp(PAD_DP) + (at / COLUMNS) * (size + painter.dp(ROW_GAP_DP))
            spot.set(middle - size / 2, top, middle + size / 2, top + size)
            icons.icon(canvas, spot, at)
            marks.centred(canvas, apps[at % apps.size], middle, top + size + painter.dp(NAME_GAP_DP), names)
        }
    }

    private companion object {
        const val HALF = 0.5f
        const val PAD_DP = 10f
        const val CARD_ROWS = 3
        const val LINE_LONG = 0.6f
        const val LINE_SHORT = 0.4f
        const val DOT_DP = 3f
        const val TITLE_DP = 11f
        const val TIME_DP = 26f
        const val DATE_GAP_DP = 6f
        const val LETTER_DP = 24f
        const val NAME_DP = 8.5f
        const val ICON_DP = 22f
        const val NAME_GAP_DP = 8f
        const val ROW_GAP_DP = 22f
        const val COLUMNS = 4
        const val ROWS = 2
        const val SAMPLE_TIME = "12:30"
        const val SAMPLE_LETTER = "A"
        const val ALPHABET = "ABCDEFG"
        const val COLUMN_LETTERS = 7
        const val COLUMN_DP = 10f
        const val MARKED = 1
    }
}
