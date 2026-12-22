package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.modes.HomeList
import com.supernova.launcher.modes.LettersLook
import com.supernova.launcher.modes.LetterScroll
import com.supernova.launcher.modes.RowSwipe
import com.supernova.launcher.ui.settings.HomeListPage

// Nebula: whether the List's preview shows its favorites or a letter picked
// beside it, by the page it stands over: a row that only shows with a letter
// picked (how the list gets to it, where its apps land, the letter's colour)
// brings one up as it is changed, and one that shows on the favorites brings
// those back. List behavior opens on a letter where it is set to come up
// otherwise than on a new list. Pure, for tests.
class ListPreviewPage {

    // The page the preview is on, set before each bind; 0 for none (a colour
    // sheet's frame).
    var page = 0
        set(value) {
            if (field != value) last = null
            field = value
        }

    var onLetter = false
        private set
    private var last: HomeList? = null

    fun follow(list: HomeList) {
        val before = last
        last = list
        onLetter = when {
            before == null -> page == HomeListPage.BEHAVIOR && !list.scrollLock && picking(list) != picking(HomeList())
            picking(before) != picking(list) -> true
            withoutPicking(before) != withoutPicking(list) -> false
            else -> onLetter
        }
    }

    // What only a picked letter shows, of the rows on this page. None on the
    // other two: the stored settings coming in after the defaults Settings
    // opens with are no change made there.
    private fun picking(list: HomeList): List<Any> = when (page) {
        HomeListPage.BEHAVIOR -> listOf(list.letterScroll, list.letterPlace)
        HomeListPage.LETTERS -> listOf(list.letters.markColor)
        else -> emptyList()
    }

    // The list but for those, and for what no preview shows: the swipes and
    // the letters' answer to a finger.
    private fun withoutPicking(list: HomeList): HomeList = list.copy(
        letterScroll = LetterScroll.SNAP,
        letterPlace = HomeList().letterPlace,
        letters = list.letters.copy(
            markColor = "", haptic = LettersLook().haptic, bubble = LettersLook().bubble
        ),
        swipeRight = RowSwipe.NONE,
        swipeLeft = RowSwipe.NONE
    )
}
