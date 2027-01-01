package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerFolderPlace
import com.jwlei.nebula.ui.DrawerLetters
import com.jwlei.nebula.ui.DrawerScrollStyle
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.DrawerStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// What Sort order and Scrollbar style show as their value.
class DrawerRowValuesTest {

    private val list = LauncherPrefs(
        drawer = DrawerPrefs(drawerStyle = DrawerStyle.VERTICAL_LIST, drawerSort = DrawerSort.ALPHA)
    )

    @Test
    fun aSortIsCalledByItsNameButForCustom() {
        for (sort in DrawerSort.entries - DrawerSort.CUSTOM) {
            assertEquals(
                EnumLabels.of(sort), DrawerRowValues.sort(list.withDrawer { copy(drawerSort = sort) }), sort.name
            )
        }
    }

    @Test
    fun customSaysHowToArrangeTheApps() {
        val off = list.withDrawer { copy(drawerSort = DrawerSort.CUSTOM) }
        assertEquals(R.string.drawer_sort_drag_off, DrawerRowValues.sort(off))

        val custom = DrawerExtras.with(off) { copy(dragOrder = true) }
        for (style in DrawerStyle.entries) {
            assertEquals(R.string.drawer_sort_drag, DrawerRowValues.sort(custom.withDrawer {
                copy(drawerStyle = style)
            }), style.name)
        }
        // No drag moves an app while the order is locked.
        val locked = custom.withDrawer { copy(drawerExtras = DrawerExtras(locked = true, dragOrder = true).encode()) }
        assertEquals(EnumLabels.of(DrawerSort.CUSTOM), DrawerRowValues.sort(locked))
    }

    @Test
    fun theLettersSayWhatTheyWaitFor() {
        val letters = list.withDrawer { copy(drawerScrollStyle = DrawerScrollStyle.ALPHABET) }
        val used = letters.withDrawer { copy(drawerSort = DrawerSort.MOST_USED) }

        assertEquals(EnumLabels.of(DrawerScrollStyle.ALPHABET), DrawerRowValues.scrollStyle(letters))
        assertEquals(R.string.scroller_letters_unsorted, DrawerRowValues.scrollStyle(used))
        assertEquals(
            EnumLabels.of(DrawerScrollStyle.ALPHABET),
            DrawerRowValues.scrollStyle(DrawerLetters.with(used) { copy(grouped = true) })
        )
        // The plain bar needs no letters.
        assertEquals(
            EnumLabels.of(DrawerScrollStyle.SCROLLBAR),
            DrawerRowValues.scrollStyle(used.withDrawer { copy(drawerScrollStyle = DrawerScrollStyle.SCROLLBAR) })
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
