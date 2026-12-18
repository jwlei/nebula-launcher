package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.R
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsWindowPreviewTest {

    @Test
    fun aPhoneWithThemedIconsSeesThatSwitch() {
        assertTrue(R.string.themed_icons in SettingsWindowPreview.rowLabels(themedIcons = true))
    }

    @Test
    fun aPhoneWithoutThemedIconsIsNotShownOne() {
        val rows = SettingsWindowPreview.rowLabels(themedIcons = false)
        assertFalse(R.string.themed_icons in rows)
        // Still a switch on and a switch off under the swatch.
        assertTrue(rows.size == 3)
    }
}
