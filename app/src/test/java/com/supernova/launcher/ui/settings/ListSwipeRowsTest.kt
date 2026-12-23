package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeList
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.RowSwipe
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// What the rows of an app's two swipes in the List say and write.
class ListSwipeRowsTest {

    private var prefs = LauncherPrefs()
    private var asked: Choice? = null
    private val rows = ListSwipeRows(
        prefs = { prefs },
        pickChoice = { asked = it },
        text = { "$it" },
        edit = { change -> prefs = HomeScreens.withList(prefs, change) }
    ).rows().map { it as SettingItem.Row }

    private fun said(right: RowSwipe, left: RowSwipe): List<String> {
        val now = HomeScreens.withList(LauncherPrefs()) { copy(swipeRight = right, swipeLeft = left) }
        return rows.map { "${it.subtitle(now)}" }
    }

    // ListTouches.claims takes both ways as soon as one is set.
    @Test
    fun nothingSaysWhetherTheHomeScreensGestureRuns() {
        val menu = "${R.string.list_swipe_menu}"
        val held = "${R.string.list_swipe_none_held}"
        val free = "${R.string.list_swipe_none_free}"

        assertEquals(listOf(menu, held), said(RowSwipe.MENU, RowSwipe.NONE))
        assertEquals(listOf(held, menu), said(RowSwipe.NONE, RowSwipe.MENU))
        assertEquals(listOf(free, free), said(RowSwipe.NONE, RowSwipe.NONE))
    }

    @Test
    fun eachRowWritesItsOwnSwipe() {
        rows.last().onClick()
        val choice = assertNotNull(asked)
        assertEquals("${R.string.list_swipe_none}", choice.labels[choice.selected])

        choice.onPick(choice.labels.indexOf("${R.string.list_swipe_hide}"))
        assertEquals(HomeList(swipeLeft = RowSwipe.HIDE), HomeScreens.list(prefs))
    }
}
