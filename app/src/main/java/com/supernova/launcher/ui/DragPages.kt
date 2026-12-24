package com.supernova.launcher.ui

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherRepository
import com.supernova.launcher.modes.HomePlace

// Whether something is on the page: one without is where an item can go, so
// neither a drag nor Move item (MovePages) adds another beside it.
internal fun LauncherModel.holdsOn(page: Int): Boolean =
    items.any { it.container == ContainerType.WORKSPACE && it.page == page }

// Nebula: the page a drag has added as it is held past the last one, or
// before the first with infinite scroll. A drag that ends with nothing
// dropped takes it away again, as Move item does: it stayed, blank and in
// view, and an empty page kept on purpose went in its place.
class DragPages {

    // The page as it is numbered once it is there, and how many there are
    // then. home: the home screen it is a page of; with the phone turned
    // mid-drag another one shows by the time it is taken away, and the number
    // is one of that one's pages.
    class Added(val page: Int, val count: Int, val home: HomePlace)

    private var added: Added? = null

    // The page to add off the end of `count` pages, beside `page`; null for
    // none: beside an empty one, at the page limit, or after one this drag
    // added already.
    fun ask(model: LauncherModel, page: Int, count: Int, forward: Boolean): Added? {
        if (added != null || count >= LauncherRepository.MAX_PAGES || !model.holdsOn(page)) return null
        return Added(if (forward) count else 0, count + 1, HomePlace.of(model)).also { added = it }
    }

    // The drag is over: the page to take away again. Something dropped, there
    // or on another page, leaves it to the empty-page rule.
    fun ended(dropped: Boolean): Added? = added.takeUnless { dropped }.also { added = null }
}
