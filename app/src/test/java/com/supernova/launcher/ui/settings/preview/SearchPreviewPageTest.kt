package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.SearchFinds
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Which state the Search page's preview shows: typing, or the empty window.
class SearchPreviewPageTest {

    private val start = LauncherPrefs()
    private val page = SearchPreviewPage().apply { follow(start) }

    @Test
    fun itStartsWithAQueryTyped() = assertTrue(page.typing)

    @Test
    fun aChangedSettingBringsUpTheStateItIsAbout() {
        val empty = start.copy(searchRecentApps = !start.searchRecentApps)
        page.follow(empty)
        assertFalse(page.typing)

        val typed = empty.copy(searchCalculator = !start.searchCalculator)
        page.follow(typed)
        assertTrue(page.typing)

        page.follow(typed.copy(searchWindowHint = !start.searchWindowHint))
        assertFalse(page.typing)
    }

    // Quick actions and Phone settings are kept with the bars' setup.
    @Test
    fun whatElseSearchFindsBringsUpTheResults() {
        page.pick(typing = false)
        page.follow(start.copy(searchBarConfig = SearchBarConfig(finds = SearchFinds(actions = false)).encode()))
        assertTrue(page.typing)
    }

    @Test
    fun aPickedStateStaysThroughASettingBothShow() {
        page.pick(typing = false)
        page.follow(start.copy(searchShortcuts = !start.searchShortcuts))
        assertFalse(page.typing)
    }

    @Test
    fun theSamePrefsAgainLeaveItAlone() {
        page.pick(typing = false)
        page.follow(start)
        assertFalse(page.typing)
    }
}
