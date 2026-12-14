package com.supernova.launcher.ui.settings

// Nebula: the settings pages behind the one showing, by their titles, for
// Back to return the way they were opened: a page can be reached from more
// than one other (a search bar's from Home screen, Search and Theme). One
// opened from outside Settings has the pages above it behind it instead.
class PageTrail {

    private val pages = ArrayDeque<Int>()

    val isEmpty: Boolean get() = pages.isEmpty()

    // page is left for another; a row of the same page leads nowhere new.
    fun leave(page: Int, next: Int) {
        if (page != next) pages.addLast(page)
    }

    // page is opened from outside: Back climbs from it to the main list, a
    // level at a time. parent: the page one is on, null for the main list.
    fun enter(page: Int, parent: (Int) -> Int?) {
        clear()
        pages.addAll(generateSequence(parent(page), parent).toList().asReversed())
        pages.addFirst(ROOT)
    }

    // The page to return to, null for out of Settings.
    fun back(): Int? = pages.removeLastOrNull()

    fun clear() = pages.clear()

    // Across a recreate, which a new accent or theme makes.
    fun save(): IntArray = pages.toIntArray()

    fun restore(saved: IntArray?) {
        clear()
        saved?.let { pages.addAll(it.asList()) }
    }

    companion object {
        // The main list, which has no title of its own here.
        const val ROOT = 0
    }
}
