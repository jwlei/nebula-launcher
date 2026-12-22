package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerFolderPlace
import com.supernova.launcher.ui.DrawerLetters
import com.supernova.launcher.ui.DrawerScrollStyle
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.DrawerStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// What Sort order and Scrollbar style show as their value.
class DrawerRowValuesTest {

    private val list = LauncherPrefs(drawerStyle = DrawerStyle.VERTICAL_LIST, drawerSort = DrawerSort.ALPHA)

    @Test
    fun aSortIsCalledByItsNameButForCustom() {
        for (sort in DrawerSort.entries - DrawerSort.CUSTOM) {
            assertEquals(EnumLabels.of(sort), DrawerRowValues.sort(list.copy(drawerSort = sort)), sort.name)
        }
    }

    @Test
    fun customSaysHowToArrangeTheApps() {
        val custom = list.copy(drawerSort = DrawerSort.CUSTOM)

        assertEquals(R.string.drawer_sort_drag, DrawerRowValues.sort(custom))
        assertEquals(
            R.string.drawer_sort_no_drag, DrawerRowValues.sort(custom.copy(drawerStyle = DrawerStyle.PAGED_GRID))
        )
        // No drag moves an app while the order is locked.
        val locked = custom.copy(drawerExtras = DrawerExtras(locked = true).encode())
        assertEquals(EnumLabels.of(DrawerSort.CUSTOM), DrawerRowValues.sort(locked))
    }

    @Test
    fun theLettersSayWhatTheyWaitFor() {
        val letters = list.copy(drawerScrollStyle = DrawerScrollStyle.ALPHABET)
        val used = letters.copy(drawerSort = DrawerSort.MOST_USED)

        assertEquals(EnumLabels.of(DrawerScrollStyle.ALPHABET), DrawerRowValues.scrollStyle(letters))
        assertEquals(R.string.scroller_letters_unsorted, DrawerRowValues.scrollStyle(used))
        assertEquals(
            EnumLabels.of(DrawerScrollStyle.ALPHABET),
            DrawerRowValues.scrollStyle(DrawerLetters.with(used) { copy(grouped = true) })
        )
        // The plain bar needs no letters.
        assertEquals(
            EnumLabels.of(DrawerScrollStyle.SCROLLBAR),
            DrawerRowValues.scrollStyle(used.copy(drawerScrollStyle = DrawerScrollStyle.SCROLLBAR))
        )
    }

    // The folders' icon among the letters, which the preview draws.
    @Test
    fun foldersHaveAnIconAtTheTopOfTheListAlone() {
        val top = DrawerFolderPlace.with(list, DrawerFolderPlace.TOP)

        assertTrue(DrawerLetters.marksFolders(top))
        assertFalse(DrawerLetters.marksFolders(DrawerFolderPlace.with(list, DrawerFolderPlace.LETTER_FIRST)))
        assertFalse(DrawerLetters.marksFolders(DrawerLetters.with(top) { copy(marks = false) }))
    }
}
