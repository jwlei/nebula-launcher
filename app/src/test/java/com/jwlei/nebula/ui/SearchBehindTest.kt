package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.SearchWindowMode
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.ui.settings.PreviewBehind
import com.jwlei.nebula.ui.settings.PreviewKind
import org.junit.Assert.assertEquals
import org.junit.Test

// What is done to the home screen behind the floating search window. The
// choice and its amounts are HomeBehind's, tested in DockBehindTest.
class SearchBehindTest {

    private val fresh = LauncherPrefs()

    @Test
    fun `the home screen is darkened and blurred behind it until set otherwise`() {
        assertEquals(FolderBehindParts.DARKEN_AND_BLUR, SearchBehind.parts(fresh))
        assertEquals(40, SearchBehind.dim(fresh))
    }

    @Test
    fun `it is a setting of its own beside the expanded dock's`() {
        val none = SearchBehind.picked(fresh, FolderBehindParts.NOTHING)
        assertEquals(DockBehind.parts(fresh), DockBehind.parts(none))
        assertEquals(
            listOf(Pref.searchBehindDim to 0, Pref.searchBehindBlur to 0),
            SearchBehind.writes(none).map { it.spec to it.value }
        )
    }

    @Test
    fun `the preview's wallpaper is blurred as the window's is, in a floating style`() {
        val floating = fresh.withSearch { copy(searchWindowMode = SearchWindowMode.WINDOW, searchBehindBlur = 100) }
        assertEquals(Pref.BG_BLUR_MAX, PreviewBehind.strength(PreviewKind.SEARCH, floating))
        val sharp = floating.withSearch { copy(searchBehindBlur = 0) }
        assertEquals(0, PreviewBehind.strength(PreviewKind.SEARCH, sharp))
    }
}
