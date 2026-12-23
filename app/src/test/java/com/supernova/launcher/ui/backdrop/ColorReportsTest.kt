package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorReportsTest {

    // Stands in for WallpaperColors: each report is an object of its own,
    // the same as the one before by what it holds.
    private data class Colors(val main: Int)

    private val dusk get() = Colors(DUSK)
    private val night get() = Colors(NIGHT)

    @Test
    fun aLiveWallpaperReportingItsColoursOverAndOverIsNoChange() {
        val reports = ColorReports(dusk)
        repeat(REPORTS) { assertFalse(reports.changed(dusk)) }
    }

    @Test
    fun otherColoursAreAChangeOnce() {
        val reports = ColorReports(dusk)
        assertTrue(reports.changed(night))
        assertFalse(reports.changed(night))
    }

    @Test
    fun coloursThatComeBackAreAChangeAgain() {
        val reports = ColorReports(dusk)
        assertTrue(reports.changed(night))
        assertTrue(reports.changed(dusk))
    }

    // The read came back empty as the home screen came up (#502).
    @Test
    fun theFirstColoursKnownAreWhatTheWallpaperHas() {
        val reports = ColorReports<Colors>()
        assertFalse(reports.changed(dusk))
        assertFalse(reports.changed(dusk))
        assertTrue(reports.changed(night))
    }

    @Test
    fun aReportWithNoColoursSaysNothingAndForgetsNothing() {
        val reports = ColorReports(dusk)
        assertFalse(reports.changed(null))
        assertFalse(reports.changed(dusk))
        assertTrue(reports.changed(night))
    }

    private companion object {
        const val DUSK = 0x7A5C8E
        const val NIGHT = 0x10142A
        const val REPORTS = 3
    }
}
