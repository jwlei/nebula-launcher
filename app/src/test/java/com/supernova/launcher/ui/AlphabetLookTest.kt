package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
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
    fun `at its default width the column is where it was before it had one`() {
        val prefs = letters(DrawerSort.ALPHA)
        assertEquals(32f, AlphabetLook.of(prefs).stripDp)
        assertEquals(14f, AlphabetLook.of(prefs).edgeDp)
        assertEquals(26, AlphabetLook.roomDp(prefs))
    }

    @Test
    fun `a wider column takes more touches and more room, its letters inside it`() {
        val widths = listOf(Pref.ALPHABET_WIDTH_MIN, 32, Pref.ALPHABET_WIDTH_MAX)
        val prefs = widths.map { letters(DrawerSort.ALPHA).copy(drawerAlphabetWidth = it) }
        val looks = prefs.map(AlphabetLook::of)
        assertEquals(widths.map { it.toFloat() }, looks.map { it.stripDp })
        assertTrue(looks.all { it.edgeDp > 0f && it.edgeDp < it.stripDp / 2 })
        assertEquals(prefs.map(AlphabetLook::roomDp).sorted().distinct(), prefs.map(AlphabetLook::roomDp))
    }

    @Test
    fun `hidden until touched, a wide column takes no room`() {
        val hidden = letters(DrawerSort.ALPHA).copy(drawerAlphabetWidth = 48, drawerAlphabetAutoHide = true)
        assertEquals(0, AlphabetLook.roomDp(hidden))
        assertEquals(48f, AlphabetLook.of(hidden).stripDp)
    }

    @Test
    fun `hidden until touched, the column can keep its room`() {
        val kept = DrawerLetters.with(letters(DrawerSort.ALPHA).copy(drawerAlphabetAutoHide = true)) {
            copy(keepRoom = true)
        }
        assertEquals(AlphabetLook.roomDp(letters(DrawerSort.ALPHA)), AlphabetLook.roomDp(kept))
        // The scrollbar never had any to keep.
        assertEquals(0, AlphabetLook.roomDp(kept.copy(drawerScrollStyle = DrawerScrollStyle.SCROLLBAR)))
        assertEquals(0, AlphabetLook.roomDp(kept.copy(drawerFastScroller = false)))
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
