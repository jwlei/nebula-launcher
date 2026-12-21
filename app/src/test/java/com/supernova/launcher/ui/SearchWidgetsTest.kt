package com.supernova.launcher.ui

import android.appwidget.AppWidgetProviderInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchWidgetsTest {
    private val home = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN

    @Test
    fun aDeclaredSearchBoxIsOffered() {
        val category = home or AppWidgetProviderInfo.WIDGET_CATEGORY_SEARCHBOX
        assertTrue(SearchWidgets.offers(category, "com.example.BarProvider", "Bar"))
    }

    @Test
    fun aHomeScreenWidgetNamedForSearchIsOffered() {
        assertTrue(SearchWidgets.offers(home, "org.mozilla.gecko.search.SearchWidgetProvider", "Firefox"))
        assertTrue(SearchWidgets.offers(home, "com.example.Widget", "Quick search"))
    }

    @Test
    fun otherWidgetsAreNot() {
        assertFalse(SearchWidgets.offers(home, "com.example.search.ClockProvider", "Clock"))
        assertFalse(SearchWidgets.offers(home, "com.example.WeatherProvider", null))
    }
}
