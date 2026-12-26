package com.supernova.launcher.ui

import com.supernova.launcher.data.PageNumbers
import kotlin.math.min

// Nebula: what the row under edit mode's page offers now. A control that
// would be refused is dimmed and takes no tap, rather than answer it with a
// message. page: the one in view, or the page count on the add-page slot past
// the last one.
internal data class EditRowState(
    val page: Int,
    val pages: Int,
    val home: Int,
    val locked: Boolean,
    val maxPages: Int
) {
    // As it will be with the page in view moved to another place.
    fun withMoved(to: Int) = copy(page = to, home = PageNumbers.afterMove(home, page, to))

    val onAddPage: Boolean get() = page >= pages
    val isHome: Boolean get() = page == home && !onAddPage
    val homeEnabled: Boolean get() = !locked && !onAddPage

    // While there is another page to fall back on.
    val canRemove: Boolean get() = !locked && !onAddPage && pages > 1
    val canAdd: Boolean get() = !locked && pages < maxPages
}

// The dots that fit: spacing apart, count of them from page first on. Many
// pages draw closer together, then only those around the one in view.
internal data class EditDots(val first: Int, val count: Int, val spacing: Float) {

    companion object {
        fun of(pages: Int, page: Int, width: Float, density: Float): EditDots {
            val least = LEAST_DP * density
            val fits = (width / least).toInt().coerceAtLeast(1)
            val count = min(pages, fits)
            val first = (page - count / 2).coerceIn(0, pages - count)
            return EditDots(first, count, min(SPACING_DP * density, width / count.coerceAtLeast(1)))
        }

        // The plus's margins in view_edit_mode.xml go by this too.
        const val SPACING_DP = 17
        private const val LEAST_DP = 10
    }
}
