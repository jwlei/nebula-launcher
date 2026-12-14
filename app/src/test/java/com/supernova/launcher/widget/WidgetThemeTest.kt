package com.supernova.launcher.widget

import com.supernova.launcher.ui.theme.MaterialSurfaces
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The widgets' Material You colours as the launcher leaves them for a widget
// drawn while it isn't running.
class WidgetThemeTest {

    @Test
    fun theColoursComeBackAsStored() {
        val colors = MaterialSurfaces.WidgetColors(
            panel = 0xFF101418.toInt(), ink = -1, muted = 0xFFC0C8D0.toInt(),
            onWallpaper = 0xFFD0E4FF.toInt(), onWallpaperMuted = 0xFFA0CAFD.toInt()
        )
        assertEquals(colors, WidgetTheme.decode(WidgetTheme.encode(colors)))
    }

    @Test
    fun nothingStoredOrCutShortIsTheWidgetsOwn() {
        assertNull(WidgetTheme.decode(""))
        assertNull(WidgetTheme.decode("{\"panel\":1}"))
    }
}
