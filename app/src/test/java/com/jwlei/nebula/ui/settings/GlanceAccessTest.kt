package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.ui.settings.GlanceAccess.Need
import com.jwlei.nebula.widget.own.GlanceSettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// At a glance's page says which access a line lacks, and only while the line
// is on.
class GlanceAccessTest {

    // A widget just placed has both lines on and neither access.
    @Test
    fun aFreshWidgetLacksBoth() {
        Need.entries.forEach { assertTrue(it.missing(GlanceSettings(), granted = false), it.name) }
    }

    @Test
    fun anAccessGivenIsNotAskedFor() {
        Need.entries.forEach { assertFalse(it.missing(GlanceSettings(), granted = true), it.name) }
    }

    @Test
    fun aLineSwitchedOffNeedsNothing() {
        val noEvents = GlanceSettings(events = false)
        assertFalse(Need.CALENDAR.missing(noEvents, granted = false))
        assertTrue(Need.NOTIFICATIONS.missing(noEvents, granted = false))

        val noMedia = GlanceSettings(media = false)
        assertTrue(Need.CALENDAR.missing(noMedia, granted = false))
        assertFalse(Need.NOTIFICATIONS.missing(noMedia, granted = false))
    }
}
