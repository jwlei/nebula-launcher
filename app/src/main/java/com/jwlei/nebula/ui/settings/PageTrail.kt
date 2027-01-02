package com.jwlei.nebula.ui.settings

// Nebula: the settings pages behind the one showing, by their titles, for
// Back to return the way they were opened: a page can be reached from more
// than one other (a search bar's from Home screen, Search and Theme). One
// opened from outside Settings has none behind it: Back goes back out.
class PageTrail {

    // A search as it was left: what was typed (nothing for the Changed
    // settings list) and the groups of its results opened past their first
    // rows (SettingsActivity.openGroups).
    data class Search(val query: String, val opened: Set<Int> = emptySet()) {
        fun key(): String = opened.joinToString(",") + "/" + query

        companion object {
            fun parse(key: String): Search = Search(
                key.substringAfter('/'), key.substringBefore('/').split(',').mapNotNull(String::toIntOrNull).toSet()
            )
        }
    }

    // A page, and the search that covered it when a result led away.
    data class Step(val page: Int, val search: Search? = null) {
        fun key(): String = listOfNotNull(page.toString(), search?.key()).joinToString(":")

        companion object {
            fun parse(key: String): Step? = key.substringBefore(':').toIntOrNull()?.let { page ->
                Step(page, key.substringAfter(':', "").takeIf { it.isNotEmpty() }?.let(Search::parse))
            }
        }
    }

    private val pages = ArrayDeque<Step>()

    val isEmpty: Boolean get() = pages.isEmpty()

    // How many are behind the page showing: tells one search's results from
    // those of another further back (PagePlaces).
    val size: Int get() = pages.size

    // page is left for another; a row of the same page leads nowhere new,
    // unless it was found by a search, whose results are then behind it.
    fun leave(page: Int, next: Int, search: Search? = null) {
        if (page != next || search != null) pages.addLast(Step(page, search))
    }

    // The Theme tab: Back goes to the main list, whatever was open before.
    fun enterTab() {
        clear()
        pages.addLast(Step(ROOT))
    }

    // The page to return to, null for out of Settings.
    fun back(): Step? = pages.removeLastOrNull()

    // The toolbar's arrow went up to page: Back then goes on from it as it did
    // when it was last open. For one that was not, over is what stands above
    // it; with nothing but pages opened from outside behind, Back leaves. Nothing
    // is over the main list, however often it is behind (Changed settings).
    fun up(page: Int, over: List<Int>) {
        if (page == ROOT) return clear()
        val before = pages.indexOfLast { it.page == page }
        val inside = pages.firstOrNull()?.page == ROOT
        if (before >= 0) {
            while (pages.size > before) pages.removeLast()
        } else {
            clear()
            if (inside) over.forEach { pages.addLast(Step(it)) }
        }
    }

    fun clear() = pages.clear()

    // Across a recreate, which a new accent or theme makes.
    fun save(): Array<String> = pages.map { it.key() }.toTypedArray()

    fun restore(saved: Array<String>?) {
        clear()
        saved?.let { pages.addAll(it.mapNotNull(Step::parse)) }
    }

    companion object {
        // The main list, which has no title of its own here.
        const val ROOT = 0
    }
}
