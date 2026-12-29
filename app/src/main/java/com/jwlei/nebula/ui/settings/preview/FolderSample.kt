package com.jwlei.nebula.ui.settings.preview

import android.content.Context
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.FolderMode
import com.jwlei.nebula.ui.FolderPopup
import kotlin.math.ceil

// Nebula: how much of an open folder the Folders preview shows: its columns
// and the rows before it would scroll, and how many apps the Folders page's
// sample folder has to fill them.
internal object FolderSample {

    // The apps it has, and those its icon has whatever the window holds.
    const val APPS = 9

    // Each is a view, built again as the bars move: many columns by many rows
    // stop here.
    private const val MOST_APPS = 40

    // A folder on the page: its columns and rows, and its apps in number.
    data class Grid(val apps: Int, val columns: Int, val rows: Int)

    // apps: the shown folder's own, null for the sample. opening: how it
    // opens (FolderStyleRows.opening), its rows null on Auto. fit: the rows
    // its window has room for, with so many columns.
    fun grid(
        context: Context,
        prefs: LauncherPrefs,
        opening: FolderLook,
        apps: Int?,
        fit: (columns: Int) -> FolderRowsFit.Rows
    ): Grid {
        val full = opening.mode(prefs.folders.folderMode) == FolderMode.IMMERSIVE
        val scale = if (prefs.folders.folderMatchDesktop) prefs.icons.iconScale else prefs.folders.folderIconScale
        val columns = { count: Int -> FolderPopup.columnsFor(context, count, prefs.folders.folderColumns, full, scale) }
        val count = apps ?: appsFor(opening.rows, columns)
        val across = columns(count)
        return Grid(count, across, rows(opening.rows, count, across, fit(across)))
    }

    // set: null for Auto. Never more than there is room for, as in the window,
    // where the rest is scrolled to or on another page; nor than the apps fill.
    fun rows(set: Int?, apps: Int, columns: Int, fit: FolderRowsFit.Rows): Int {
        val most = set ?: Int.MAX_VALUE
        return FolderPopup.pagedRows(apps, columns, minOf(most, fit.most), minOf(most, fit.overDots))
    }

    // The sample's apps: nine, or for more rows than those fill as many as do,
    // the last row full where that leaves the columns as they are (Auto
    // columns go by the apps).
    fun appsFor(rows: Int?, columnsOf: (Int) -> Int): Int {
        if (rows == null || filled(APPS, columnsOf(APPS)) >= rows) return APPS
        val least = (APPS..MOST_APPS).firstOrNull { filled(it, columnsOf(it)) >= rows } ?: MOST_APPS
        val even = (rows * columnsOf(least)).coerceAtMost(MOST_APPS)
        return if (columnsOf(even) == columnsOf(least)) even else least
    }

    private fun filled(apps: Int, columns: Int): Int = ceil(apps / columns.coerceAtLeast(1).toFloat()).toInt()
}
