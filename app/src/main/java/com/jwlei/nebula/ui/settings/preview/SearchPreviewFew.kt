package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.search.SearchResult

// Nebula: what the search window's preview shows of a query's results at rest
// over its page: what the row changed last puts in, or the first results
// where that is nothing: the top hit, or a row of apps. Pure, for tests.
internal object SearchPreviewFew {

    fun results(all: List<SearchResult>, about: SearchPart?, topHit: Boolean, columns: Int): List<SearchResult> {
        val apps = all.filterIsInstance<SearchResult.App>()
        return when {
            // Apps in one row: with a second one to see it gone.
            about == SearchPart.APPS -> apps.take(2 * columns)
            // Alone, the ways to search on would say that nothing was found.
            about == SearchPart.WEB -> apps.take(columns) + all.filter { partOf(it) == about }
            has(all, about) -> all.filter { partOf(it) == about }
            else -> apps.take(if (topHit) 1 else columns)
        }
    }

    // The top hit gives its place to what the row is about.
    fun topHit(all: List<SearchResult>, about: SearchPart?): Boolean =
        about != SearchPart.APPS && about != SearchPart.WEB && !has(all, about)

    private fun has(all: List<SearchResult>, about: SearchPart?) =
        about != null && all.any { partOf(it) == about }

    // Without the providers' marks under the results, but where they are what
    // the row is about.
    fun prefs(prefs: LauncherPrefs, about: SearchPart?): LauncherPrefs =
        if (about == SearchPart.WEB) prefs else prefs.withSearch { copy(searchWeb = false) }

    private fun partOf(result: SearchResult): SearchPart? = when (result) {
        is SearchResult.Calculation -> SearchPart.CALCULATION
        is SearchResult.Contact -> SearchPart.CONTACT
        is SearchResult.Folder -> SearchPart.FOLDER
        is SearchResult.Card -> SearchPart.CARD
        is SearchResult.Web -> SearchPart.WEB
        is SearchResult.Action -> SearchPart.FINDS
        is SearchResult.Shortcut -> SearchPart.SHORTCUT
        else -> null
    }
}
