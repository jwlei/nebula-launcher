package com.supernova.launcher.widget.own

import com.supernova.launcher.widget.BlurPanelConfig
import com.supernova.launcher.widget.LookSource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The built-in panel goes off with a background picked for the widget, which
// it would cover, and with nothing else.
class BuiltInPanelTest {

    private val none = BlurPanelConfig.plain(cornerDp = 16)
    private val red = none.copy(color = "#80FF0000")

    @Test
    fun aPickedBackgroundTurnsItOff() {
        assertTrue(BuiltInPanel.givesWay(none, red))
        assertTrue(BuiltInPanel.givesWay(red, red.copy(color = "#8000FF00")))
        assertTrue(BuiltInPanel.givesWay(none, none.copy(blur = 40)))
        assertTrue(BuiltInPanel.givesWay(red, red.copy(gradient = true)))
    }

    // Colors from, as worn: the source's own background shows.
    @Test
    fun coloursFromElsewhereTurnItOff() {
        assertTrue(BuiltInPanel.givesWay(none, red.from(LookSource.THEME)))
    }

    // One that has a background under its panel from before keeps both
    // through a change of anything else.
    @Test
    fun whatIsNoBackgroundLeavesIt() {
        assertFalse(BuiltInPanel.givesWay(red, red.copy(contentColor = "#FFFFFFFF")))
        assertFalse(BuiltInPanel.givesWay(red, red.copy(cornerDp = 30, borderWidth = 2)))
        assertFalse(BuiltInPanel.givesWay(none, none.copy(cornerDp = 30)))
        assertFalse(BuiltInPanel.givesWay(red, red))
    }

    @Test
    fun aBackgroundTakenAwayLeavesIt() {
        assertFalse(BuiltInPanel.givesWay(red, none))
        assertFalse(BuiltInPanel.givesWay(none, none.copy(color = "#00FF0000")))
    }

    @Test
    fun allButThePhotoFrameHaveOne() {
        OwnWidget.entries.forEach { kind ->
            assertTrue(kind.name, BuiltInPanel.has(kind) == (kind != OwnWidget.PHOTO))
        }
        assertFalse(BuiltInPanel.has(null))
    }
}
