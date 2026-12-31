package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.TopRowPlace
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerLetters
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.DrawerSortSide
import com.jwlei.nebula.ui.DrawerTabStyle
import com.jwlei.nebula.ui.settings.preview.DrawerPart.DOCK
import com.jwlei.nebula.ui.settings.preview.DrawerPart.FAVORITES
import com.jwlei.nebula.ui.settings.preview.DrawerPart.HEADINGS
import com.jwlei.nebula.ui.settings.preview.DrawerPart.MORE_APPS
import com.jwlei.nebula.ui.settings.preview.DrawerPart.SEARCH
import com.jwlei.nebula.ui.settings.preview.DrawerPart.SORT
import com.jwlei.nebula.ui.settings.preview.DrawerPart.TABS
import com.jwlei.nebula.ui.settings.TabBarPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Which parts of the drawer its settings preview shows beside the apps.
class DrawerPreviewPageTest {

    private val start = LauncherPrefs()
    private val tabs = start.withDrawer {
        copy(drawerTabStyle = DrawerTabStyle.entries.first { it != start.drawer.drawerTabStyle })
    }

    private fun on(page: Int) = DrawerPreviewPage().also {
        it.page = page
        it.follow(start)
    }

    @Test
    fun aPageOfOnePartIsAboutIt() {
        assertEquals(SEARCH, on(R.string.drawer_search_bar).about)
        assertEquals(DOCK, on(R.string.drawer_dock).about)
        assertEquals(TABS, on(TabBarPage.TITLE).about)
        assertNull(on(R.string.settings_section_drawer).about)
    }

    @Test
    fun aChangedRowBringsUpItsPart() {
        val page = on(R.string.settings_section_drawer)
        page.follow(tabs)
        assertEquals(TABS, page.about)
        // One that every part shows leaves it there.
        page.follow(tabs.withDrawer { copy(drawerIconScale = 1.5f) })
        assertEquals(TABS, page.about)
        page.follow(tabs.withDrawer {
            copy(drawerIconScale = 1.5f, drawerSortButtons = !start.drawer.drawerSortButtons)
        })
        assertEquals(SORT, page.about)
        // The tabs too, whose row has the button while there is one.
        assertEquals(setOf(SORT, TABS), page.needed(tabs))
    }

    @Test
    fun theSortButtonsSideIsAboutTheSortButton() {
        val page = on(R.string.settings_section_drawer)
        page.follow(DrawerExtras.with(start) { copy(sortSide = DrawerSortSide.START) })
        assertEquals(SORT, page.about)
        // By the search bar it brings up that instead of the tabs.
        val inBar = DrawerExtras.with(
            start.withDrawer { copy(drawerSortButtons = true) }
        ) { copy(sortSide = DrawerSortSide.BAR_END) }
        assertEquals(setOf(SORT, SEARCH), page.needed(inBar))
    }

    // The defaults stand in until the stored settings are read.
    @Test
    fun manyChangesAtOnceAreNoRows() {
        val page = on(R.string.settings_section_drawer)
        page.follow(tabs.withDrawer { copy(drawerSortButtons = !start.drawer.drawerSortButtons) })
        assertNull(page.about)
    }

    @Test
    fun anotherPageStartsAnew() {
        val page = on(R.string.settings_section_drawer)
        page.follow(tabs)
        page.page = R.string.drawer_dock
        page.follow(tabs)
        assertEquals(DOCK, page.about)
    }

    @Test
    fun theLineUnderALettersFirstAppsHasAppsUnderIt() {
        val ranked = start.withDrawer { copy(drawerSort = DrawerSort.entries.first { it.ranks }) }
        val page = on(R.string.settings_section_drawer)
        page.follow(ranked)
        page.follow(DrawerLetters.with(ranked) { copy(headingSp = 30) })
        assertEquals(setOf(HEADINGS, MORE_APPS), page.needed(ranked))
        assertEquals(setOf(HEADINGS), page.needed(start))
    }

    @Test
    fun theDockShowsOnlyWhereItIsWhatIsChanged() {
        val tall = mapOf(SEARCH to 84, DOCK to 100)
        assertEquals(setOf(SEARCH), DrawerPreviewPage.shown(tall, emptySet(), room = 500))
        assertEquals(setOf(DOCK), DrawerPreviewPage.shown(tall, setOf(DOCK), room = 110))
        val page = on(R.string.settings_section_drawer)
        page.follow(DrawerExtras.with(start) { copy(dock = dock.copy(enabled = !dock.enabled)) })
        assertEquals(DOCK, page.about)
    }

    @Test
    fun theFavoritesRowShowsOnlyWhileItIsWhatIsChanged() {
        val page = on(R.string.settings_section_drawer)
        page.follow(DrawerExtras.with(start) { copy(topRow = topRow.copy(place = TopRowPlace.BOTTOM)) })
        assertEquals(FAVORITES, page.about)
        val tall = mapOf(SEARCH to 84, FAVORITES to 90)
        assertEquals(setOf(SEARCH), DrawerPreviewPage.shown(tall, emptySet(), room = 500))
        assertEquals(setOf(FAVORITES), DrawerPreviewPage.shown(tall, setOf(FAVORITES), room = 100))
    }

    @Test
    fun whatIsNeededComesFirstThenWhatFits() {
        val tall = mapOf(SEARCH to 84, TABS to 48, SORT to 48)
        assertEquals(setOf(SEARCH), DrawerPreviewPage.shown(tall, emptySet(), room = 100))
        assertEquals(setOf(TABS, SORT), DrawerPreviewPage.shown(tall, setOf(TABS), room = 100))
        assertEquals(setOf(SEARCH), DrawerPreviewPage.shown(tall, setOf(SEARCH), room = 20))
        // One the drawer hasn't got is no matter.
        assertEquals(setOf(SEARCH), DrawerPreviewPage.shown(tall, setOf(DOCK), room = 100))
    }
}
