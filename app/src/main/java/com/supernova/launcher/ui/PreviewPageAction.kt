package com.supernova.launcher.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: what a page in Desktop previews can be told to do, in the menu of
// its three dots and as its picture's screen reader actions.
internal enum class PreviewPageAction(@StringRes val label: Int, @DrawableRes val icon: Int) {
    MAKE_HOME(R.string.previews_make_home, R.drawable.ic_home_house),
    EARLIER(R.string.a11y_move_earlier, R.drawable.glyph_move_earlier),
    LATER(R.string.a11y_move_later, R.drawable.glyph_move_later),
    REMOVE(R.string.previews_remove_page, R.drawable.ic_menu_remove);

    // fromMenu: the menu was opened on this very page, so it moves this one,
    // however soon after the last move (PageMoveTaps).
    fun run(page: Int, host: DesktopPreviewsOverlay.Host, fromMenu: Boolean = false) = when (this) {
        MAKE_HOME -> host.setDefaultPage(page)
        EARLIER -> host.movePage(page, page - 1, dragged = fromMenu)
        LATER -> host.movePage(page, page + 1, dragged = fromMenu)
        REMOVE -> host.removePage(page)
    }

    companion object {
        // Those that would do something. A locked layout takes none away:
        // each then says that it is locked (DesktopLock). None for a home
        // page alone, which then has no three dots.
        fun of(page: Int, pages: Int, home: Int): List<PreviewPageAction> = entries.filter {
            when (it) {
                MAKE_HOME -> page != home
                EARLIER -> page > 0
                LATER -> page < pages - 1
                REMOVE -> pages > 1
            }
        }
    }
}
