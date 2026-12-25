package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.ui.FolderPopup
import kotlin.test.Test
import kotlin.test.assertEquals

// The rows and apps an open folder shows in the Folders preview.
class FolderSampleTest {

    // Auto columns on a phone that has room for five.
    private val auto = { apps: Int -> FolderPopup.autoColumns(apps, fits = 5) }

    // Auto is as many as there is room for, never more than the apps fill.
    @Test
    fun autoShowsTheRowsTheFoldersAppsFill() {
        assertEquals(3, FolderSample.rows(null, apps = 9, columns = 3, fitting = 6))
        // Seventeen in five columns.
        assertEquals(4, FolderSample.rows(null, apps = 17, columns = 5, fitting = 6))
        assertEquals(6, FolderSample.rows(null, apps = 60, columns = 5, fitting = 6))
        assertEquals(1, FolderSample.rows(null, apps = 0, columns = 2, fitting = 6))
    }

    @Test
    fun aNumberSetIsShownAsFarAsTheAppsGo() {
        assertEquals(2, FolderSample.rows(2, apps = 17, columns = 5, fitting = 6))
        assertEquals(4, FolderSample.rows(8, apps = 17, columns = 5, fitting = 6))
        assertEquals(1, FolderSample.rows(3, apps = 2, columns = 3, fitting = 6))
    }

    // 60% of an 890dp screen, 72% of it full screen, and a phone on its side.
    @Test
    fun aRowMoreFitsFullScreenAndFewerOnItsSide() {
        assertEquals(6, FolderSample.rowsThatFit(890, fullScreen = false, row = 88f))
        assertEquals(7, FolderSample.rowsThatFit(890, fullScreen = true, row = 88f))
        assertEquals(2, FolderSample.rowsThatFit(411, fullScreen = false, row = 88f))
        assertEquals(1, FolderSample.rowsThatFit(100, fullScreen = false, row = 88f))
    }

    // The sample folder shows every number of rows that can be set.
    @Test
    fun theSampleHasTheAppsForTheRowsSet() {
        assertEquals(listOf(9, 9, 9), listOf(null, 1, 3).map { FolderSample.appsFor(it, auto) })
        for (rows in 1..8) {
            val apps = FolderSample.appsFor(rows, auto)
            assertEquals(rows, FolderSample.rows(rows, apps, auto(apps), fitting = 6), "$apps apps")
        }
        assertEquals(16, FolderSample.appsFor(4, auto))
        assertEquals(40, FolderSample.appsFor(8, auto))
    }

    // Columns set: nine still, the last row not full, until more are needed.
    @Test
    fun setColumnsAreFilledTooButNeverWithMoreThanForty() {
        assertEquals(9, FolderSample.appsFor(2) { 5 })
        assertEquals(15, FolderSample.appsFor(3) { 5 })
        assertEquals(8 * 2, FolderSample.appsFor(8) { 2 })
        assertEquals(40, FolderSample.appsFor(8) { 10 })
    }
}
