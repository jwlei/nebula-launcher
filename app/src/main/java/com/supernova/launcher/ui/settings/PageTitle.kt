package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes

// Nebula: a page's title as its toolbar has it, and where it is (place) on
// a line under it, for a page that needs one. Every page goes by its own full
// name: the toolbar title wraps to two lines rather than cut it (C1), so the
// search bars' pages are Desktop search bar and Drawer search bar again.
class PageTitle private constructor(@StringRes val title: Int, @StringRes val place: Int? = null) {

    companion object {
        fun of(@StringRes section: Int): PageTitle = PageTitle(section)
    }
}
