package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageTitleTest {

    // C1: the search bars' pages go by their full names, as every page does.
    @Test
    fun theSearchBarsGoByTheirFullNames() {
        assertEquals(R.string.desktop_search_bar, PageTitle.of(R.string.desktop_search_bar).title)
        assertEquals(R.string.drawer_search_bar, PageTitle.of(R.string.drawer_search_bar).title)
        assertNull(PageTitle.of(R.string.drawer_search_bar).place)
    }

    @Test
    fun anyOtherPageGoesByItsOwnName() {
        val page = PageTitle.of(R.string.settings_section_dock)

        assertEquals(R.string.settings_section_dock, page.title)
        assertNull(page.place)
    }
}
