package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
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
        assertFalse(OverlapHint.due(LauncherPrefs(widgetOverlap = true), told = false))
        assertFalse(OverlapHint.due(LauncherPrefs(overlapWhenPlacing = true), told = false))
        assertFalse(OverlapHint.due(LauncherPrefs(desktopLocked = true), told = false))
    }
}
