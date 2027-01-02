package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PagesAboveTest {

    @Test
    fun aPageLinkedFromSeveralStandsUnderItsSurface() {
        assertEquals(R.string.settings_section_home, PagesAbove.of(R.string.desktop_search_bar))
        assertEquals(R.string.settings_section_drawer, PagesAbove.of(R.string.drawer_search_bar))
    }

    @Test
    fun aPageOfTheMainListIsUnderIt() {
        assertEquals(PageTrail.ROOT, PagesAbove.of(R.string.settings_section_drawer))
        assertEquals(PageTrail.ROOT, PagesAbove.of(R.string.style_tab))
    }

    @Test
    fun aWidgetsPageIsTwoLevelsUnderHomeScreen() = assertEquals(
        listOf(PageTrail.ROOT, R.string.settings_section_home, R.string.widgets_page),
        PagesAbove.all(WidgetStylePage.TITLE)
    )

    @Test
    fun everyPageLeadsToTheMainList() {
        assertTrue(PagesAbove.all(PageTrail.ROOT).isEmpty())
        PagesAbove.subPages.forEach { assertEquals(PageTrail.ROOT, PagesAbove.all(it).first()) }
    }
}
