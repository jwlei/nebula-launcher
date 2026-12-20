package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class UndoBarTest {

    @Test
    fun aRemovalOffersUndoUnlessTheSettingIsOff() {
        assertTrue(UndoBar.afterRemove(LauncherPrefs(undoRemove = true)))
        assertFalse(UndoBar.afterRemove(LauncherPrefs(undoRemove = false)))
    }

    @Test
    fun everyUndoBarStaysFourSeconds() {
        assertEquals(4000, UndoBar.DURATION_MS)
    }
}
