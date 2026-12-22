package com.supernova.launcher.ui

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Where the home page sits across a wallpaper that scrolls with the pages:
// the same from edit mode and from Settings, which has no pager to ask.
class WallpaperSourcesTest {

    private fun offset(mode: WallpaperScrollMode, model: LauncherModel): Float? =
        WallpaperSources.homeOffset(LauncherPrefs(wallpaperScrollMode = mode.name), model)

    @Test
    fun aStillWallpaperHasNoPlaceForTheHomePage() {
        assertNull(offset(WallpaperScrollMode.OFF, LauncherModel(pageCount = 3, defaultPage = 1)))
    }

    @Test
    fun theHomePageIsPlacedAmongThePages() {
        val model = LauncherModel(pageCount = 3, defaultPage = 0)

        assertEquals(0f, offset(WallpaperScrollMode.ON, model))
        assertEquals(1f, offset(WallpaperScrollMode.REVERSE, model))
        assertEquals(0.5f, offset(WallpaperScrollMode.ON, model.copy(defaultPage = 1)))
    }

    // The pager shows a page for every item, whatever pageCount says.
    @Test
    fun aPagePastThePageCountCounts() {
        val item = LauncherItem(
            id = "a", itemType = ItemType.APP, container = ContainerType.WORKSPACE, page = 2,
            packageName = "p.a", className = "c.a"
        )

        val model = LauncherModel(items = listOf(item), pageCount = 1, defaultPage = 1)

        assertEquals(0.5f, offset(WallpaperScrollMode.ON, model))
    }

    @Test
    fun aHomePageThatIsGoneIsTheLastOne() {
        assertEquals(1f, offset(WallpaperScrollMode.ON, LauncherModel(pageCount = 2, defaultPage = 7)))
    }
}
