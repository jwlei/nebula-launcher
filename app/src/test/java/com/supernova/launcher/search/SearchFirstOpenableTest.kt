package com.supernova.launcher.search

import com.supernova.launcher.data.LaunchableApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchFirstOpenableTest {

    private val app = SearchResult.App(LaunchableApp("p", "c", "App"))
    private val folder = SearchResult.Folder("id", null, "Folder", null)
    private val shortcut = SearchResult.Shortcut("p", "s", "Shortcut", 0L, null)
    private val contact = SearchResult.Contact(1L, "key", "Name", null)
    private val web = SearchResult.Web("q", WebEngine(WebProvider.GOOGLE))

    @Test
    fun followsTheListsOrderNotTheProviders() {
        assertEquals(app, SearchResult.firstOpenable(listOf(contact, shortcut, folder, app, web)))
        assertEquals(folder, SearchResult.firstOpenable(listOf(contact, shortcut, folder, web)))
        assertEquals(shortcut, SearchResult.firstOpenable(listOf(contact, shortcut, web)))
        assertEquals(contact, SearchResult.firstOpenable(listOf(contact, web)))
    }

    // Nebula: one the query names is above the apps; one it may not mean, and
    // a page of the phone's settings, don't take Enter from what was found.
    @Test
    fun anActionOpensOnEnterWhereItsRowIs() {
        fun action(quick: Boolean, onEnter: Boolean = true) =
            SearchResult.Action("id", "Do it", 0, android.content.Intent(), quick = quick, onEnter = onEnter)
        val named = action(quick = true)
        val page = action(quick = false)
        assertEquals(named, SearchResult.firstOpenable(listOf(named, app)))
        assertEquals(app, SearchResult.firstOpenable(listOf(action(quick = true, onEnter = false), app, page)))
        assertEquals(page, SearchResult.firstOpenable(listOf(page, shortcut, web)))
        assertNull(SearchResult.firstOpenable(listOf(action(quick = true, onEnter = false), web)))
    }

    // Nebula: "booking.com" opens the app of that name; with none, the site.
    @Test
    fun anAppFoundTakesEnterFromASite() {
        val site = SearchResult.Action(
            "id", "Open booking.com", 0, android.content.Intent(), quick = true, overApps = false
        )
        assertEquals(app, SearchResult.firstOpenable(listOf(site, app, web)))
        assertEquals(site, SearchResult.firstOpenable(listOf(site, folder, web)))
    }

    @Test
    fun onlyWebLeavesNothingToOpen() {
        assertNull(SearchResult.firstOpenable(listOf(web, SearchResult.Calculation("1+1", "2"))))
    }
}
