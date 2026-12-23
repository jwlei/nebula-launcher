package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.IconGlass
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.theme.SurfaceId
import kotlin.test.Test
import kotlin.test.assertEquals

class SheetGlassTest {

    // Each of the three by its own setting, and no other surface at all.
    @Test
    fun glassIsEachSurfacesOwn() {
        fun drawn(prefs: LauncherPrefs) = SurfaceId.entries.filter { SheetGlass.isDrawn(prefs, it) }
        val bars = SearchBarConfig.DEFAULT
        val home = bars.copy(desktop = bars.desktop.copy(glass = IconGlass.CLEAR.name))
        val drawer = bars.copy(drawer = bars.drawer.copy(glass = IconGlass.CLEAR.name))
        val plain = LauncherPrefs(folderGlass = IconGlass.OFF)

        assertEquals(emptyList(), drawn(plain))
        assertEquals(listOf(SurfaceId.SEARCH_BAR), drawn(plain.copy(searchBarConfig = home.encode())))
        assertEquals(listOf(SurfaceId.DRAWER_SEARCH_BAR), drawn(plain.copy(searchBarConfig = drawer.encode())))
        assertEquals(listOf(SurfaceId.FOLDER), drawn(plain.copy(folderGlass = IconGlass.CLEAR)))
    }
}
