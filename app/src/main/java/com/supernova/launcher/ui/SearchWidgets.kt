package com.supernova.launcher.ui

import android.appwidget.AppWidgetProviderInfo

// Nebula: which widgets the search bar's Replace offers. A widget can declare
// itself a search box, but few do: Firefox's, DuckDuckGo's and Brave's search
// widgets are plain home screen widgets, so they were missing from the list
// (Supernova #700). Those are told by their name: the provider's class
// ("SearchWidgetProvider"), which no language changes, or the label.
object SearchWidgets {
    fun offers(category: Int, providerClass: String, label: String?): Boolean =
        category and AppWidgetProviderInfo.WIDGET_CATEGORY_SEARCHBOX != 0 ||
            named(providerClass.substringAfterLast('.')) || named(label)

    private fun named(text: String?): Boolean = text?.contains("search", ignoreCase = true) == true
}
