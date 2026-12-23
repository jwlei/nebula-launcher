package com.supernova.launcher.ui

import com.supernova.launcher.search.AppMatcher

// Nebula: the action picker's search. Its field stands over the tabs, so it
// finds what is on any of them: "Spotify" typed over the actions is on the
// Apps tab, not nowhere.
internal object PickerSearch {

    // The rows that match, by the tab they are on, in the tabs' order; a tab
    // with none is left out. Matched as one list: a word one typo off counts
    // only where no tab has a better match, as within a single list.
    fun <T> hits(tabs: List<List<T>>, query: String, keys: (T) -> List<String>): Map<Int, List<T>> {
        val all = tabs.flatMapIndexed { tab, rows -> rows.map { tab to it } }
        return AppMatcher.filterAny(all, query) { keys(it.second) }.groupBy({ it.first }, { it.second })
    }
}
