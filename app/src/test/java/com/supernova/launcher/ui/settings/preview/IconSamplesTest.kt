package com.supernova.launcher.ui.settings.preview

import kotlin.test.Test
import kotlin.test.assertEquals

class IconSamplesTest {

    private val apps = listOf("Clock", "Notes", "Google Calendar", "Mail", "Maps", "Music", "Old game")

    private fun arrange(from: List<String>, old: String? = null) = IconSamples.arrange(from, old) { it }

    @Test
    fun aLongNameAndTheOldStyleIconStandLast() {
        assertEquals(listOf("Clock", "Notes", "Mail", "Google Calendar", "Old game"), arrange(apps, "Old game"))
    }

    @Test
    fun withNoOldStyleIconTheNextAppStandsThere() {
        assertEquals(listOf("Clock", "Notes", "Mail", "Maps", "Google Calendar"), arrange(apps))
    }

    @Test
    fun theThemedIconStandsFirstAndOnce() {
        val shown = IconSamples.arrange(apps, "Old game", themed = "Maps") { it }
        assertEquals(listOf("Maps", "Clock", "Notes", "Google Calendar", "Old game"), shown)
        val both = IconSamples.arrange(apps, "Maps", themed = "Maps") { it }
        assertEquals(listOf("Maps", "Clock", "Notes", "Mail", "Google Calendar"), both)
    }

    // One removed or hidden since it was found is not shown.
    @Test
    fun anOldStyleAppNoLongerListedIsLeftOut() {
        assertEquals(arrange(apps), arrange(apps, "Gone"))
    }

    @Test
    fun aLongSingleWordDoesNotCountAsTwoLines() {
        val names = listOf("Settingsettings", "Clock")

        assertEquals(names, arrange(names))
    }

    @Test
    fun anAppBothLongAndOldStyleIsShownOnce() {
        assertEquals(listOf("Clock", "Google Calendar"), arrange(listOf("Google Calendar", "Clock"), "Google Calendar"))
    }
}
