package com.supernova.launcher.ui.settings.preview

import android.content.Context
import com.supernova.launcher.modes.AppRow
import com.supernova.launcher.modes.LetterRow
import com.supernova.launcher.modes.ListLook
import com.supernova.launcher.modes.ListRow
import com.supernova.launcher.ui.dp

// Nebula: how much of the List its preview shows at rest over a page: the
// favorites there is room for, then the first letter with a line of its apps,
// and as many letters beside them as can be read. Heights in px of the list
// itself, unscaled. Pure but for of, for tests.
internal class ListPreviewFew(
    private val tall: Int,
    private val favorite: Line,
    private val app: Line,
    private val letterTall: Int,
    // The favorites have the list to themselves: no apps under them, or none
    // the list gets to.
    private val alone: Boolean,
    private val letters: Int
) {
    // One line of apps: a row, or a line of tiles.
    data class Line(val tall: Int, val apps: Int)

    // The favorites' part of the height: what a letter and its line leave.
    val favoritesShare: Float =
        if (alone) 1f else ((tall - letterTall - app.tall) / tall.toFloat()).coerceIn(LEAST_SHARE, MOST_SHARE)

    // A widget takes the lines it covers.
    fun home(rows: List<ListRow>): List<ListRow> {
        val favorites = rows.firstOrNull() as? ListRow.Favorites
        val under = rows.drop(if (favorites == null) 0 else 1)
        val share = if (favorites == null) 0f else favoritesShare
        val held = favorites?.let { ListRow.Favorites(cut(it.items, linesIn(tall * share, favorite))) }
        return listOfNotNull(held) + if (alone && held != null) emptyList() else fill(under, tall * (1 - share))
    }

    fun ofLetter(rows: List<ListRow>): List<ListRow> = fill(rows, tall.toFloat())

    fun letters(all: List<String>): List<String> = all.take(letters)

    private fun cut(items: List<ListRow>, lines: Int): List<ListRow> {
        var left = lines * favorite.apps
        return items.takeWhile { item ->
            val fits = left > 0
            left -= (item as? ListRow.Widget)?.widget?.let { it.cols.coerceAtMost(favorite.apps) * it.rows } ?: 1
            fits
        }
    }

    // The first letter's apps, as many lines of them as fit, one at least.
    private fun fill(rows: List<ListRow>, room: Float): List<ListRow> {
        val head = rows.takeWhile { it is ListRow.Letter }
        val apps = rows.drop(head.size).takeWhile { it !is ListRow.Letter }
        return head + apps.take(linesIn(room - letterTall * head.size, app) * app.apps)
    }

    private fun linesIn(room: Float, line: Line): Int = (room / line.tall.coerceAtLeast(1)).toInt().coerceAtLeast(1)

    companion object {
        private const val LEAST_SHARE = 0.4f
        private const val MOST_SHARE = 0.7f

        // Of the letters' column: one letter, and the search button and the
        // room at its ends.
        private const val LETTER_DP = 16
        private const val SEARCH_DP = 64
        private const val ENDS_DP = 16

        fun of(context: Context, look: ListLook, tall: Int): ListPreviewFew {
            val list = look.list
            val column = tall - context.dp(ENDS_DP) - if (list.search.shown) context.dp(SEARCH_DP) else 0
            val favorites = if (list.favoriteGrid) list.favoriteColumns else 1
            return ListPreviewFew(
                tall,
                Line(AppRow.heightOf(context, look, favorite = true), favorites),
                Line(AppRow.heightOf(context, look), if (list.grid) list.columns else 1),
                if (list.headers) LetterRow.heightOf(context, look) else 0,
                alone = !list.allApps || list.scrollLock,
                letters = (column / context.dp(LETTER_DP)).coerceAtLeast(1)
            )
        }
    }
}
