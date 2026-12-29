package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// How much of the dock its page's preview shows.
class DockPreviewTest {

    @Test
    fun asManyRowsShowAsFit() {
        val rows = listOf(88, 88, 88)
        assertEquals(2, DockRowsFit.rows(rows, around = 24, most = 209))
        assertEquals(2, DockRowsFit.rows(rows, around = 24, most = 200))
        assertEquals(1, DockRowsFit.rows(rows, around = 25, most = 200))
        assertEquals(3, DockRowsFit.rows(rows, around = 24, most = 288))
    }

    @Test
    fun rowsAreCountedFromTheBottomOne() =
        assertEquals(2, DockRowsFit.rows(listOf(60, 60, 100), around = 20, most = 200))

    @Test
    fun theBottomRowAlwaysShows() = assertEquals(1, DockRowsFit.rows(listOf(140, 140), around = 24, most = 104))

    private val change = DockRowsChange()
    private val one = LauncherPrefs(dock = DockPrefs(dockRows = 1))

    @Test
    fun theWholeDockShowsWhileItsRowsAreTheLastChange() {
        change.follow(one)
        assertFalse(change.shown)
        change.follow(one.withDock { copy(dockRows = 3) })
        assertTrue(change.shown)
        change.follow(one.withDock { copy(dockRows = 3) })
        assertTrue(change.shown)
        change.follow(one.withDock { copy(dockRows = 3, dockCount = 6) })
        assertFalse(change.shown)
    }

    @Test
    fun foldingThePreviewEndsIt() {
        change.follow(one)
        change.follow(one.withDock { copy(dockRows = 2) })
        change.fold()
        assertFalse(change.shown)
        change.follow(one.withDock { copy(dockRows = 2) })
        assertFalse(change.shown)
        change.follow(one.withDock { copy(dockRows = 3) })
        assertTrue(change.shown)
    }

    @Test
    fun anotherPageEndsIt() {
        change.follow(one)
        change.follow(one.withDock { copy(dockRows = 2) })
        change.follow(null)
        assertFalse(change.shown)
        change.follow(one)
        assertFalse(change.shown)
    }
}
