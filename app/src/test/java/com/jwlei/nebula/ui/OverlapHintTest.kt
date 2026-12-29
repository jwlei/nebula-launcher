package com.jwlei.nebula.ui

import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.WidgetPrefs
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OverlapHintTest {

    @Test
    fun toldOnceWhileNothingMayOverlap() {
        assertTrue(OverlapHint.due(LauncherPrefs(), told = false))
        assertFalse(OverlapHint.due(LauncherPrefs(), told = true))
    }

    @Test
    fun notWithAChoiceMadeNorOnALockedLayout() {
        assertFalse(OverlapHint.due(LauncherPrefs(widgets = WidgetPrefs(widgetOverlap = true)), told = false))
        assertFalse(OverlapHint.due(LauncherPrefs(home = HomePrefs(overlapWhenPlacing = true)), told = false))
        assertFalse(OverlapHint.due(LauncherPrefs(home = HomePrefs(desktopLocked = true)), told = false))
    }
}
