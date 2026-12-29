package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.search.CustomSearchChip
import com.jwlei.nebula.search.SearchResult
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchFinds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Which state the Search page's preview shows: typing, or the empty window.
class SearchPreviewPageTest {

    private val start = LauncherPrefs()
    private val page = SearchPreviewPage().apply { follow(start) }

    @Test
    fun itStartsWithAQueryTyped() = assertTrue(page.typing)

    @Test
    fun aChangedSettingBringsUpTheStateItIsAbout() {
        val empty = start.withSearch { copy(searchRecentApps = !start.search.searchRecentApps) }
        page.follow(empty)
        assertFalse(page.typing)

        val typed = empty.withSearch { copy(searchCalculator = !start.search.searchCalculator) }
        page.follow(typed)
        assertTrue(page.typing)

        page.follow(typed.withSearch { copy(searchWindowHint = !start.search.searchWindowHint) })
        assertFalse(page.typing)
    }

    // Quick actions and Phone settings are kept with the bars' setup.
    @Test
    fun whatElseSearchFindsBringsUpTheResults() {
        page.pick(typing = false)
        page.follow(start.withSearch {
            copy(searchBarConfig = SearchBarConfig(finds = SearchFinds(actions = false)).encode())
        })
        assertTrue(page.typing)
    }

    // So are the user's own providers, which are the web's.
    @Test
    fun anOwnProviderBringsUpTheResults() {
        page.pick(typing = false)
        val own = listOf(CustomSearchChip("Books", "https://example.org/?q=%s"))
        page.follow(start.withSearch { copy(searchBarConfig = SearchBarConfig(providers = own).encode()) })
        assertTrue(page.typing)
        assertEquals(SearchPart.WEB, page.about)
    }

    @Test
    fun aPickedStateStaysThroughASettingBothShow() {
        page.pick(typing = false)
        page.follow(start.withSearch { copy(searchShortcuts = !start.search.searchShortcuts) })
        assertFalse(page.typing)
    }

    @Test
    fun theSamePrefsAgainLeaveItAlone() {
        page.pick(typing = false)
        page.follow(start)
        assertFalse(page.typing)
    }

    // At rest it shows little more than what that setting puts in.
    @Test
    fun itSaysWhatTheLastChangeIsAbout() {
        assertNull(page.about)
        val contacts = start.withSearch { copy(searchContacts = !start.search.searchContacts) }
        page.follow(contacts)
        assertEquals(SearchPart.CONTACT, page.about)
        page.follow(contacts.withSearch {
            copy(searchCalculator = !start.search.searchCalculator, searchFolders = !start.search.searchFolders)
        })
        assertNull(page.about)
    }

    @Test
    fun theTopResultsSwitchesAreAboutItAndNotTheOtherFinds() {
        fun after(finds: SearchFinds): SearchPart? = SearchPreviewPage().apply {
            follow(start)
            follow(start.withSearch { copy(searchBarConfig = SearchBarConfig(finds = finds).encode()) })
        }.about
        assertEquals(SearchPart.TOP_HIT, after(SearchFinds(topCard = false)))
        assertEquals(SearchPart.TOP_HIT, after(SearchFinds(topShortcuts = false)))
        assertEquals(SearchPart.FINDS, after(SearchFinds(actions = false)))
    }

    @Test
    fun atRestTheFirstResultsOrTheRowsOwn() {
        val app = LaunchableApp(packageName = "a", className = "", label = "a", userSerial = 0)
        val apps = List(9) { SearchResult.App(app.copy(packageName = "$it")) }
        val sum = SearchResult.Calculation("1+1", "2")
        val all = listOf(sum) + apps
        fun shown(of: List<SearchResult>, about: SearchPart?, hit: Boolean = true) =
            SearchPreviewFew.results(of, about, hit && SearchPreviewFew.topHit(of, about), columns = 4)
        assertEquals(apps.take(1), shown(all, null))
        assertEquals(apps.take(4), shown(all, null, hit = false))
        assertEquals(listOf<SearchResult>(sum), shown(all, SearchPart.CALCULATION))
        // Turned off, it leaves the first results.
        assertEquals(apps.take(1), shown(apps, SearchPart.CALCULATION))
        assertEquals(apps.take(8), shown(all, SearchPart.APPS))
        assertEquals(apps.take(4), shown(all, SearchPart.WEB))
    }
}
