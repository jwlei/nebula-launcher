package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.FolderPopup
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// A change to the surfaces' styles starts from the ones the prefs hold and
// leaves every other setting alone, and the corner rows built on it read
// back what they wrote.
class StyleEditsTest {

    private val dock = SurfaceStyle(borderWidth = 2)
    private val prefs = LauncherPrefs(
        home = HomePrefs(gridCols = 7), styleConfig = StyleConfig().with(SurfaceId.DOCK, dock).encode()
    )

    private fun corners(radius: Float) = LauncherPrefs().withStyle {
        with(SurfaceId.FOLDER, SurfaceStyle(cornerRadii = List(4) { radius }))
    }

    @Test
    fun aStyleChangeKeepsTheOtherStylesAndSettings() {
        val changed = prefs.withStyle { with(SurfaceId.FOLDER, SurfaceStyle(borderWidth = 1)) }

        val expected = StyleConfig().with(SurfaceId.DOCK, dock).with(SurfaceId.FOLDER, SurfaceStyle(borderWidth = 1))
        assertEquals(expected.encode(), changed.styleConfig)
        assertEquals(prefs, changed.copy(styleConfig = prefs.styleConfig))
    }

    @Test
    fun aCornerIsAllFourAndKeepsTheRestOfTheStyle() {
        val changed = SurfaceTemplate.withCorner(prefs, SurfaceId.DOCK, 12)

        assertEquals(
            dock.copy(cornerRadii = List(4) { 12f }), StyleConfig.decode(changed.styleConfig).styleFor(SurfaceId.DOCK)
        )
        assertEquals(12, SurfaceTemplate.corner(changed, SurfaceId.DOCK))
        assertNull(SurfaceTemplate.corner(prefs, SurfaceId.DOCK))
    }

    // Unset it is the stock card's; an imported one may be a fraction.
    @Test
    fun theFolderWindowsCornerIsRoundedAndTheStockCardsUntilSet() {
        assertEquals(FolderPopup.DEFAULT_WINDOW_RADIUS_DP, FolderWindowRows.cornerOf(LauncherPrefs()))
        assertEquals(8, FolderWindowRows.cornerOf(corners(7.6f)))
        assertEquals(12, FolderWindowRows.cornerOf(SurfaceTemplate.withCorner(prefs, SurfaceId.FOLDER, 12)))
    }
}
