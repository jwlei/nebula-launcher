package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: a page's title as its toolbar has it. The search bars' names are
// too long for the room its buttons leave, so their pages are both titled
// Search bar, with where that bar is (place) on a line under it.
class PageTitle private constructor(@StringRes val title: Int, @StringRes val place: Int? = null) {

    companion object {
        fun of(@StringRes section: Int): PageTitle = when (section) {
            R.string.desktop_search_bar -> PageTitle(R.string.feed_search_show, R.string.settings_section_home)
            R.string.drawer_search_bar -> PageTitle(R.string.feed_search_show, R.string.settings_section_drawer)
            else -> PageTitle(section)
        }
    }
}
