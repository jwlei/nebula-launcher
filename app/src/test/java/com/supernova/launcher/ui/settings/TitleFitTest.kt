package com.supernova.launcher.ui.settings

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TitleFitTest {

    private val title = "Home screen search bar"

    @Test
    fun aTitleShownWholeIsNotCut() {
        assertFalse(TitleFit.cut(ellipsized = 0, shownEnd = title.length, length = title.length))
    }

    @Test
    fun aTitleEndingInDotsIsCut() {
        assertTrue(TitleFit.cut(ellipsized = 4, shownEnd = title.length, length = title.length))
    }

    @Test
    fun aTitleBrokenOffAtAWordWithoutDotsIsCut() {
        // Android 9 showed "Home screen search " and dropped "bar".
        assertTrue(TitleFit.cut(ellipsized = 0, shownEnd = "Home screen search ".length, length = title.length))
    }
}
