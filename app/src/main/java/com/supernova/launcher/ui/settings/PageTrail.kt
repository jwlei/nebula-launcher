package com.supernova.launcher.ui.settings

// Nebula: the settings pages behind the one showing, by their titles, for
// Back to return the way they were opened: a page can be reached from more
// than one other (a search bar's from Home screen, Search and Theme). One
// opened from outside Settings has the pages above it behind it instead.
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

    // page is opened from outside: Back climbs from it to the main list, a
    // level at a time. parent: the page one is on, null for the main list.
    fun enter(page: Int, parent: (Int) -> Int?) {
        clear()
        pages.addAll(generateSequence(parent(page), parent).toList().asReversed().map { Step(it) })
        pages.addFirst(Step(ROOT))
    }

    // The page to return to, null for out of Settings.
    fun back(): Step? = pages.removeLastOrNull()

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
