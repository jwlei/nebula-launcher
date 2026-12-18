package com.supernova.launcher.ui

import android.content.Context
import kotlin.math.max
import kotlin.math.min

// Nebula: fits a sheet's list to the window. The widget list and the icon
// grid ask for a fixed height (their layouts), which on a phone turned
// sideways or in split screen is taller than the window: the sheet ran off
// the top and the list's end could not be reached. They keep that height
// where it fits and give up the rest where it doesn't, and the icon grid
// takes more columns where the sheet is wider than a phone.
object SheetFit {

    // What a sheet keeps over its list: the status bar, grab handle, title
    // and search field.
    private const val CHROME_DP = 200
    // A list never shrinks past a few rows.
    private const val MIN_LIST_DP = 160
    // Material's cap on a modal sheet's width (material_bottom_sheet_max_width,
    // private to the library).
    private const val SHEET_MAX_DP = 640
    // The narrowest an icon choice gets before another column is added;
    // the five a phone shows are wider than this.
    private const val ICON_CELL_DP = 76
    private const val MIN_ICON_COLUMNS = 5

    // A list's height: its own, or what the window leaves under the chrome.
    fun listHeightPx(preferredPx: Int, windowHeightPx: Int, density: Float): Int {
        val room = windowHeightPx - (CHROME_DP * density).toInt()
        return min(preferredPx, max((MIN_LIST_DP * density).toInt(), room))
    }

    fun listHeightPx(context: Context, preferredPx: Int): Int {
        val density = context.resources.displayMetrics.density
        val window = (context.resources.configuration.screenHeightDp * density).toInt()
        return listHeightPx(preferredPx, window, density)
    }

    // Columns for icon choices across a sheet `windowWidthDp` wide (capped
    // as Material caps it) with `paddingDp` of list padding in all.
    fun iconColumns(windowWidthDp: Int, paddingDp: Int): Int =
        max(MIN_ICON_COLUMNS, (min(windowWidthDp, SHEET_MAX_DP) - paddingDp) / ICON_CELL_DP)
}
