package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The letter column shows only over a list in name order: sorted by date or
// use there are no letters, and the scrollbar stands in, with no gutter.
class AlphabetLookTest {

    private fun letters(sort: DrawerSort) =
        LauncherPrefs(drawerScrollStyle = DrawerScrollStyle.ALPHABET, drawerSort = sort)

    @Test
    fun `name orders keep the letter column and its room`() {
        for (sort in listOf(DrawerSort.ALPHA, DrawerSort.ALPHA_REVERSE, DrawerSort.CUSTOM)) {
            assertTrue(AlphabetLook.lettered(letters(sort)))
            assertTrue(AlphabetLook.roomDp(letters(sort)) > 0)
        }
    }

    @Test
    fun `date and use orders fall back to the scrollbar, with no room`() {
        for (sort in listOf(DrawerSort.INSTALL_DATE, DrawerSort.MOST_USED, DrawerSort.RECENTLY_USED)) {
            assertFalse(AlphabetLook.lettered(letters(sort)))
            assertEquals(0, AlphabetLook.roomDp(letters(sort)))
        }
    }

    @Test
    fun `the scrollbar style has no letters`() {
        assertFalse(AlphabetLook.lettered(LauncherPrefs(drawerScrollStyle = DrawerScrollStyle.SCROLLBAR)))
    }

    @Test
    fun `only letters that stay in sight take room beside the list`() {
        for (hides in listOf(false, true)) {
            val bar = LauncherPrefs(drawerScrollStyle = DrawerScrollStyle.SCROLLBAR, drawerAlphabetAutoHide = hides)
            assertEquals(0, AlphabetLook.roomDp(bar))
        }
        assertEquals(0, AlphabetLook.roomDp(letters(DrawerSort.ALPHA).copy(drawerAlphabetAutoHide = true)))
    }
}
