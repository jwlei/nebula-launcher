package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.IconGlass
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.theme.SurfaceId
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
        val plain = LauncherPrefs(folders = FolderPrefs(folderGlass = IconGlass.OFF))

        assertEquals(emptyList(), drawn(plain))
        assertEquals(listOf(SurfaceId.SEARCH_BAR), drawn(plain.withSearch { copy(searchBarConfig = home.encode()) }))
        assertEquals(listOf(SurfaceId.DRAWER_SEARCH_BAR), drawn(plain.withSearch {
            copy(searchBarConfig = drawer.encode())
        }))
        assertEquals(listOf(SurfaceId.FOLDER), drawn(plain.withFolders { copy(folderGlass = IconGlass.CLEAR) }))
    }
}
