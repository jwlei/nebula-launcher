package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.WidgetPrefs
import kotlin.test.Test
import kotlin.test.assertEquals

// One row over the two overlap switches it was, stored as they were.
class DropOverlapTest {

    private fun stored(widgets: Boolean, anything: Boolean) =
        LauncherPrefs(widgets = WidgetPrefs(widgetOverlap = widgets), home = HomePrefs(overlapWhenPlacing = anything))

    @Test
    fun theStoredSwitchesReadAsOneChoice() {
        assertEquals(DropOverlap.NOT_ALLOWED, DropOverlap.of(stored(widgets = false, anything = false)))
        assertEquals(DropOverlap.WIDGETS, DropOverlap.of(stored(widgets = true, anything = false)))
        assertEquals(DropOverlap.ANYTHING, DropOverlap.of(stored(widgets = false, anything = true)))
    }

    // The fourth way they could be set: a drop then lands on anything, as
    // with the wider switch alone.
    @Test
    fun bothSwitchesOnReadAsOverAnything() {
        assertEquals(DropOverlap.ANYTHING, DropOverlap.of(stored(widgets = true, anything = true)))
    }

    @Test
    fun aFreshInstallAllowsNone() {
        assertEquals(DropOverlap.NOT_ALLOWED, DropOverlap.of(LauncherPrefs()))
    }

    @Test
    fun aPickIsReadBackAsItself() {
        DropOverlap.entries.forEach { pick ->
            val written = pick.writes().associate { it.spec.key to it.value }

            assertEquals(setOf(Pref.widgetOverlap.key, Pref.overlapWhenPlacing.key), written.keys)
            assertEquals(
                pick,
                DropOverlap.of(
                    stored(
                        widgets = written.getValue(Pref.widgetOverlap.key),
                        anything = written.getValue(Pref.overlapWhenPlacing.key)
                    )
                )
            )
        }
    }
}
