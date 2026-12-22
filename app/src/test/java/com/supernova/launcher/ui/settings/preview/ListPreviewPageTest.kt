package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.R
import com.supernova.launcher.modes.HomeList
import com.supernova.launcher.modes.LetterScroll
import com.supernova.launcher.modes.RowSwipe
import com.supernova.launcher.ui.LetterPlace
import com.supernova.launcher.ui.settings.HomeListPage
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// When the List's preview shows a picked letter rather than the favorites.
class ListPreviewPageTest {

    private val start = HomeList()
    private val smooth = start.copy(letterScroll = LetterScroll.SMOOTH)

    private fun on(page: Int, list: HomeList = start) = ListPreviewPage().also {
        it.page = page
        it.follow(list)
    }

    @Test
    fun howAPickedLetterComesUpBringsOneUp() {
        val page = on(HomeListPage.BEHAVIOR)
        assertFalse(page.onLetter)

        page.follow(smooth)
        assertTrue(page.onLetter)
        page.follow(smooth.copy(letterPlace = LetterPlace.BOTTOM))
        assertTrue(page.onLetter)
    }

    @Test
    fun aRowThePreviewCantShowLeavesItWhereItIs() {
        val page = on(HomeListPage.BEHAVIOR, smooth)
        page.follow(smooth.copy(swipeLeft = RowSwipe.HIDE, letters = smooth.letters.copy(haptic = false)))
        assertTrue(page.onLetter)
    }

    @Test
    fun lockingTheListBringsTheFavoritesBack() {
        val page = on(HomeListPage.BEHAVIOR, smooth)
        page.follow(smooth.copy(scrollLock = true))
        assertFalse(page.onLetter)
        assertFalse(on(HomeListPage.BEHAVIOR, smooth.copy(scrollLock = true)).onLetter)
    }

    @Test
    fun thePickedLettersColorBringsOneUp() {
        val page = on(HomeListPage.LETTERS)
        page.follow(start.copy(letters = start.letters.copy(markColor = "#FFFF0000")))
        assertTrue(page.onLetter)
    }

    // The defaults stand in until the stored settings are read.
    @Test
    fun theFirstPageKeepsTheFavoritesAsTheSettingsLoad() {
        val page = on(R.string.home_list)
        page.follow(smooth)
        assertFalse(page.onLetter)
    }

    @Test
    fun anotherPageStartsAnew() {
        val page = on(HomeListPage.BEHAVIOR, smooth)
        page.page = HomeListPage.BACKGROUNDS
        page.follow(smooth)
        assertFalse(page.onLetter)
    }
}
