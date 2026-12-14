package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Which list Search by index's preview shows.
class IndexPreviewPageTest {

    private val start = LauncherPrefs()
    private val page = IndexPreviewPage().apply { follow(start) }

    @Test
    fun itStartsOnTheIndexList() = assertFalse(page.showsApps)

    @Test
    fun aChangedSettingBringsUpTheListItIsAbout() {
        val apps = IndexApps.with(start) { copy(columns = 3) }
        page.follow(apps)
        assertTrue(page.showsApps)

        page.follow(apps.copy(indexTileSize = start.indexTileSize + 5))
        assertFalse(page.showsApps)
    }

    @Test
    fun aPickedListStaysThroughASettingBothShare() {
        page.pick(apps = true)
        page.follow(start)
        page.follow(SurfaceSpacing.with(start, SurfaceId.INDEX) { it.copy(marginSide = 40) })
        assertTrue(page.showsApps)
    }

    @Test
    fun followingTheDrawerAgainStaysOnTheAppList() {
        val own = IndexApps.withOwn(start, true)
        page.follow(own)
        page.follow(IndexApps.withOwn(own, false))
        assertTrue(page.showsApps)
    }
}
