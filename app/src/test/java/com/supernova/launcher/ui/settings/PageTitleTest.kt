package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageTitleTest {

    @Test
    fun theSearchBarsShareATitleAndAreToldApartByPlace() {
        val desktop = PageTitle.of(R.string.desktop_search_bar)
        val drawer = PageTitle.of(R.string.drawer_search_bar)

        assertEquals(desktop.title, drawer.title)
        assertNotEquals(desktop.place, drawer.place)
    }

    @Test
    fun anyOtherPageGoesByItsOwnName() {
        val page = PageTitle.of(R.string.settings_section_dock)

        assertEquals(R.string.settings_section_dock, page.title)
        assertNull(page.place)
    }
}
