package com.supernova.launcher.ui.settings.preview

import android.content.Context
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderMode
import com.supernova.launcher.ui.FolderPopup
import com.supernova.launcher.ui.dp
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
    // opens (FolderStyleRows.opening), its rows null on Auto.
    fun grid(context: Context, prefs: LauncherPrefs, opening: FolderLook, apps: Int?): Grid {
        val full = opening.mode(prefs.folderMode) == FolderMode.IMMERSIVE
        val scale = if (prefs.folderMatchDesktop) prefs.iconScale else prefs.folderIconScale
        val columns = { count: Int -> FolderPopup.columnsFor(context, count, prefs.folderColumns, full, scale) }
        val count = apps ?: appsFor(opening.rows, columns)
        val row = context.dp(ICON_DP) * scale + context.dp(ROUND_ICON_DP) + context.dp(prefs.folderPaddingV)
        val fitting = rowsThatFit(context.resources.displayMetrics.heightPixels, full, row)
        return Grid(count, columns(count), rows(opening.rows, count, columns(count), fitting))
    }

    // set: null for Auto, as many as there is room for. No more than the
    // apps fill.
    fun rows(set: Int?, apps: Int, columns: Int, fitting: Int): Int =
        minOf(set ?: fitting, filled(apps, columns)).coerceAtLeast(1)

    // As the window has room for them (FolderPopup.show), about: its bars
    // and dock are not known here.
    fun rowsThatFit(screen: Int, fullScreen: Boolean, row: Float): Int =
        (screen * (if (fullScreen) FULL_SHARE else CARD_SHARE) / row).toInt().coerceAtLeast(1)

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

    private const val CARD_SHARE = 0.6f
    private const val FULL_SHARE = 0.72f

    // A tile: its icon, and its padding and label (item_icon.xml).
    private const val ICON_DP = 48
    private const val ROUND_ICON_DP = 36
}
