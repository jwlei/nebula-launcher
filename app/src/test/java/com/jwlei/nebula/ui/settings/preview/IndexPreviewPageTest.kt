package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withIndex
import com.jwlei.nebula.ui.IndexApps
import com.jwlei.nebula.ui.IndexFill
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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

        page.follow(apps.withIndex { copy(indexTileSize = start.index.indexTileSize + 5) })
        assertFalse(page.showsApps)
    }

    @Test
    fun aPickedListStaysThroughASettingBothShare() {
        page.pick(apps = true)
        page.follow(start)
        page.follow(SurfaceSpacing.with(start, SurfaceId.INDEX) { it.copy(marginSide = 40) })
        assertTrue(page.showsApps)
    }

    private fun placed(fill: IndexFill, fixed: Boolean) =
        SurfaceSpacing.with(start, SurfaceId.INDEX) { it.copy(fill = fill, fixedSize = fixed) }

    @Test
    fun thePositionOfTheAppsShowsOnThemUntilSomethingElseChanges() {
        val bottom = placed(IndexFill.BOTTOM, fixed = true)
        page.follow(bottom)
        assertTrue(page.showsApps)
        assertTrue(page.aboutPosition)

        page.follow(bottom.withIndex { copy(indexTileSize = start.index.indexTileSize + 5) })
        assertFalse(page.aboutPosition)
    }

    // The preview has one height, so a change it can't show leaves it alone.
    @Test
    fun aChangeThePreviewCannotShowLeavesTheLetters() {
        page.follow(placed(IndexFill.TOP, fixed = true))
        page.follow(placed(IndexFill.TOP, fixed = false))
        assertFalse(page.showsApps)
        assertEquals(IndexFill.TOP, IndexPreviewPage.position(placed(IndexFill.BOTTOM, fixed = false)))
    }

    @Test
    fun aPositionShowsOnTheFullestLetterThatFitsOneRow() {
        val counts = listOf(2, 9, 4, 1)
        assertEquals(1, IndexPreviewPage.letterAt(counts, columns = 4, oneRow = false))
        assertEquals(2, IndexPreviewPage.letterAt(counts, columns = 4, oneRow = true))
        assertEquals(1, IndexPreviewPage.letterAt(listOf(8, 9), columns = 4, oneRow = true))
        assertNull(IndexPreviewPage.letterAt(emptyList(), columns = 4, oneRow = true))
    }

    @Test
    fun followingTheDrawerAgainStaysOnTheAppList() {
        val own = IndexApps.withOwn(start, true)
        page.follow(own)
        page.follow(IndexApps.withOwn(own, false))
        assertTrue(page.showsApps)
    }
}
