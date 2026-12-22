package com.supernova.launcher.ui

import com.supernova.launcher.ui.PreviewPageAction.EARLIER
import com.supernova.launcher.ui.PreviewPageAction.LATER
import com.supernova.launcher.ui.PreviewPageAction.MAKE_HOME
import com.supernova.launcher.ui.PreviewPageAction.REMOVE
import org.junit.Assert.assertEquals
import org.junit.Test

// Lock layout has no say in it: each action then says that it is locked.
class PreviewPageActionTest {

    @Test
    fun aPageBetweenOthersHasThemAll() {
        assertEquals(listOf(MAKE_HOME, EARLIER, LATER, REMOVE), PreviewPageAction.of(page = 1, pages = 3, home = 0))
    }

    @Test
    fun theFirstAndTheLastPageMoveOneWay() {
        assertEquals(listOf(MAKE_HOME, LATER, REMOVE), PreviewPageAction.of(page = 0, pages = 3, home = 1))
        assertEquals(listOf(MAKE_HOME, EARLIER, REMOVE), PreviewPageAction.of(page = 2, pages = 3, home = 1))
    }

    @Test
    fun theHomePageIsNotMadeSoAgain() {
        assertEquals(listOf(EARLIER, LATER, REMOVE), PreviewPageAction.of(page = 1, pages = 3, home = 1))
    }

    @Test
    fun thePageAloneHasNone() {
        assertEquals(emptyList<PreviewPageAction>(), PreviewPageAction.of(page = 0, pages = 1, home = 0))
    }
}
