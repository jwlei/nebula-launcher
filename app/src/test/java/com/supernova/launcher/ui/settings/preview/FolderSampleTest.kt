package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.ui.FolderPopup
import kotlin.test.Test
import kotlin.test.assertEquals

// The rows and apps an open folder shows in the Folders preview.
class FolderSampleTest {

    // Auto columns on a phone that has room for five.
    private val auto = { apps: Int -> FolderPopup.autoColumns(apps, fits = 5) }

    private val six = FolderRowsFit.Rows(6)

    // Auto is as many as there is room for, never more than the apps fill.
    @Test
    fun autoShowsTheRowsTheFoldersAppsFill() {
        assertEquals(3, FolderSample.rows(null, apps = 9, columns = 3, six))
        // Seventeen in five columns.
        assertEquals(4, FolderSample.rows(null, apps = 17, columns = 5, six))
        assertEquals(6, FolderSample.rows(null, apps = 60, columns = 5, six))
        assertEquals(1, FolderSample.rows(null, apps = 0, columns = 2, six))
    }

    @Test
    fun aNumberSetIsShownAsFarAsTheAppsGo() {
        assertEquals(2, FolderSample.rows(2, apps = 17, columns = 5, six))
        assertEquals(4, FolderSample.rows(8, apps = 17, columns = 5, six))
        assertEquals(1, FolderSample.rows(3, apps = 2, columns = 3, six))
    }

    // The window has room for six: the bar at seven or eight shows no more.
    @Test
    fun aNumberSetStopsAtTheRowsThatFit() {
        val shown = (1..8).map { rows ->
            val apps = FolderSample.appsFor(rows, auto)
            FolderSample.rows(rows, apps, auto(apps), six)
        }
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 6, 6), shown)
        assertEquals(1, FolderSample.rows(8, apps = 40, columns = 5, FolderRowsFit.Rows(0)))
    }

    // Turning pages, the dots take a row's room once there are more than one.
    @Test
    fun aFolderOfSeveralPagesHasTheRowsOverItsDots() {
        val paged = FolderRowsFit.Rows(most = 6, overDots = 5)
        assertEquals(6, FolderSample.rows(6, apps = 30, columns = 5, paged))
        assertEquals(5, FolderSample.rows(8, apps = 40, columns = 5, paged))
        assertEquals(3, FolderSample.rows(3, apps = 40, columns = 5, paged))
    }

    // As many as fill the rows set, whatever of them fits.
    @Test
    fun theSampleHasTheAppsForTheRowsSet() {
        assertEquals(listOf(9, 9, 9), listOf(null, 1, 3).map { FolderSample.appsFor(it, auto) })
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
