package com.supernova.launcher.ui.theme

import android.graphics.Canvas
import android.graphics.RectF
import android.view.View
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withClip
import com.supernova.launcher.R

// Nebula: what stands on a surface's plate in its small picture
// (SurfaceSampleView), with real words, so each tile reads as the part it
// shows: a search bar's hint, the dock's and a folder's apps with their
// names, the open drawer (DrawerSamplePicture), a list's rows, Search by
// index's letters, a menu's rows. Text in the look's text colour, and its
// accent where the part has one.
internal class SurfaceSampleContents(
    private val view: View,
    private val painter: SamplePainter,
    private val plate: SamplePainter.Plate
) {
    private val marks = SampleMarks(view)
    private val icons = PresetSampleIcons(glass = null)
    private val drawer = DrawerSamplePicture(view, marks, icons, plate)
    private val apps = view.resources.getStringArray(R.array.sample_apps)
    private val search = view.context.getString(R.string.drawer_search_hint)
    private val folder = view.context.getString(R.string.folder)
    private val menu = listOf(R.string.app_info, R.string.uninstall, R.string.edit).map(view.context::getString)
    private val text = plate.resolved.text
    private val accent = plate.resolved.accent
    private val names = SampleMarks.Ink(text, NAME_DP)
    private val words = SampleMarks.Ink(text, WORD_DP)
    private val hint = SampleMarks.Ink(ColorUtils.setAlphaComponent(text, HINT_ALPHA), WORD_DP)
    private val letter = SampleMarks.Ink(text, LETTER_DP)
    private val marked = SampleMarks.Ink(accent, LETTER_DP)
    private val spot = RectF()

    fun sized() = drawer.sized()

    // Inside the plate: a word longer than it is cut off at its edge.
    fun draw(canvas: Canvas, surface: SurfaceId, place: SurfaceSamplePlace) = canvas.withClip(plate.area) {
        when (place) {
            SurfaceSamplePlace.BAR -> bar(this)
            SurfaceSamplePlace.DOCK -> dock(this)
            SurfaceSamplePlace.PAGE -> when (surface) {
                SurfaceId.DRAWER -> drawer.draw(this)
                SurfaceId.INDEX -> tiles(this)
                else -> list(this)
            }
            SurfaceSamplePlace.WINDOW -> if (surface == SurfaceId.FOLDER) folder(this) else menu(this)
            SurfaceSamplePlace.COLUMN -> letters(this)
        }
    }

    // The magnifier, the hint, and its button in the accent.
    private fun bar(canvas: Canvas) {
        val area = plate.area
        marks.lens(canvas, area.left + area.height() / 2, area.centerY(), text)
        marks.word(canvas, search, area.left + area.height(), area.centerY(), hint)
        painter.dot(canvas, area.right - area.height() / 2, area.centerY(), BUTTON_DP, accent)
    }

    // The apps and their names, together in the middle of the dock.
    private fun dock(canvas: Canvas) {
        val block = painter.dp(ICON_DP + NAME_GAP_DP + NAME_DP)
        apps(canvas, plate.area.centerY() - block / 2, apps.size)
    }

    // count apps across the plate, their tops at top, each over its name.
    private fun apps(canvas: Canvas, top: Float, count: Int) {
        val area = plate.area
        val size = painter.dp(ICON_DP)
        val slot = area.width() / count
        repeat(count) { at ->
            val middle = area.left + slot * (at + HALF)
            spot.set(middle - size / 2, top, middle + size / 2, top + size)
            icons.icon(canvas, spot, at)
            val nameY = top + size + painter.dp(NAME_GAP_DP + NAME_DP / 2)
            marks.centred(canvas, apps[at % apps.size], middle, nameY, names)
        }
    }

    // Its name over a row of its apps.
    private fun folder(canvas: Canvas) {
        val area = plate.area
        marks.centred(canvas, folder, area.centerX(), area.top + painter.dp(TITLE_Y_DP), words)
        apps(canvas, area.top + painter.dp(FOLDER_APPS_DP), FOLDER_APPS)
    }

    // A menu's rows, the first led by the accent.
    private fun menu(canvas: Canvas) {
        val area = plate.area
        val step = area.height() / (menu.size + 1)
        val pad = painter.dp(PAD_DP)
        menu.forEachIndexed { row, word ->
            val y = area.top + step * (row + 1)
            painter.dot(canvas, area.left + pad, y, DOT_DP, if (row == 0) accent else text)
            marks.word(canvas, word, area.left + pad * 2, y, words)
        }
    }

    // The A-Z list's rows: an app and its name.
    private fun list(canvas: Canvas) {
        val area = plate.area
        val size = painter.dp(LIST_ICON_DP)
        val pad = painter.dp(PAD_DP)
        repeat(LIST_ROWS) { row ->
            val top = area.top + pad + row * (size + pad)
            spot.set(area.left + pad, top, area.left + pad + size, top + size)
            icons.icon(canvas, spot, row)
            marks.word(canvas, apps[row % apps.size], spot.right + pad, spot.centerY(), words)
        }
    }

    // Search by index: a tile a letter, one of them on the accent.
    private fun tiles(canvas: Canvas) {
        val area = plate.area
        val pad = painter.dp(PAD_DP)
        val size = (area.width() - pad * (TILE_COLUMNS + 1)) / TILE_COLUMNS
        ALPHABET.take(TILE_COLUMNS * TILE_ROWS).forEachIndexed { at, char ->
            val left = area.left + pad + (at % TILE_COLUMNS) * (size + pad)
            val top = area.top + pad + (at / TILE_COLUMNS) * (size + pad)
            spot.set(left, top, left + size, top + size)
            val tint = if (at == MARKED) {
                ColorUtils.setAlphaComponent(accent, MARKED_ALPHA)
            } else {
                ColorUtils.setAlphaComponent(text, TILE_ALPHA)
            }
            marks.chip(canvas, spot, TILE_RADIUS_DP, tint)
            marks.centred(canvas, char.toString(), spot.centerX(), spot.centerY(), letter)
        }
    }

    // The letters down the list's side, one of them in the accent.
    private fun letters(canvas: Canvas) {
        val area = plate.area
        val step = area.height() / (COLUMN_LETTERS + 1)
        ALPHABET.take(COLUMN_LETTERS).forEachIndexed { at, char ->
            val ink = if (at == MARKED) marked else letter
            marks.centred(canvas, char.toString(), area.centerX(), area.top + step * (at + 1), ink)
        }
    }

    private companion object {
        const val HALF = 0.5f
        const val ALPHABET = "ABCDEFGHIJKL"
        const val NAME_DP = 8.5f
        const val WORD_DP = 10f
        const val LETTER_DP = 10f
        const val HINT_ALPHA = 0x99
        const val BUTTON_DP = 4f
        const val DOT_DP = 2f
        const val PAD_DP = 8f
        const val ICON_DP = 22f
        const val NAME_GAP_DP = 4f
        const val TITLE_Y_DP = 15f
        const val FOLDER_APPS_DP = 34f
        const val FOLDER_APPS = 3
        const val LIST_ICON_DP = 18f
        const val LIST_ROWS = 4
        const val TILE_COLUMNS = 4
        const val TILE_ROWS = 2
        const val TILE_RADIUS_DP = 8f
        const val TILE_ALPHA = 0x1F
        const val MARKED = 1
        const val MARKED_ALPHA = 0x8C
        const val COLUMN_LETTERS = 7
    }
}
