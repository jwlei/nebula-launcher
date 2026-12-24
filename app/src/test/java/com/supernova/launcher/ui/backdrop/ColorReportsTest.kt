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

    @Test
    fun aLiveWallpaperChangingItsColoursAsItPlaysIsNoChange() {
        val reports = ColorReports(dusk, live = SKY)
        assertFalse(reports.changed(night, SKY))
        assertFalse(reports.changed(dusk, SKY))
    }

    // Its first report can come in the colours the still one had.
    @Test
    fun aLiveWallpaperSetAfterAStillOneIsAChangeOnce() {
        val reports = ColorReports(dusk)
        assertTrue(reports.changed(dusk, SKY))
        assertFalse(reports.changed(night, SKY))
    }

    @Test
    fun aStillWallpaperSetAfterALiveOneIsAChangeOnce() {
        val reports = ColorReports(dusk, live = SKY)
        assertTrue(reports.changed(dusk))
        assertFalse(reports.changed(dusk))
    }

    @Test
    fun anotherLiveWallpaperIsAChange() {
        val reports = ColorReports(dusk, live = SKY)
        assertTrue(reports.changed(dusk, RAIN))
    }

    // The still wallpaper's own colours are compared with the last the live
    // one had, not with those from before it.
    @Test
    fun afterALiveWallpaperAStillOnesColoursCountAgain() {
        val reports = ColorReports(dusk, live = SKY)
        assertFalse(reports.changed(night, SKY))
        assertTrue(reports.changed(night))
        assertFalse(reports.changed(night))
        assertTrue(reports.changed(dusk))
    }

    @Test
    fun aLiveWallpaperThatGivesNoColoursIsNoChange() {
        val reports = ColorReports<Colors>(live = SKY)
        assertFalse(reports.changed(null, SKY))
        assertFalse(reports.changed(dusk, SKY))
    }

    private companion object {
        const val DUSK = 0x7A5C8E
        const val NIGHT = 0x10142A
        const val REPORTS = 3
        const val SKY = "com.example.sky/.Sky"
        const val RAIN = "com.example.rain/.Rain"
    }
}
