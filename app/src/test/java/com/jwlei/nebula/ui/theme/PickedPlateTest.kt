package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.IconGlass
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.DrawerSearchBarConfig
import com.jwlei.nebula.ui.SearchBarConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PickedPlateTest {

    private val white = 0xFFFFFFFF.toInt()
    private val pale = 0xFFF2E9D8.toInt()
    private val dark = 0xFF1C1D22.toInt()

    private fun picked(id: SurfaceId, style: SurfaceStyle = SurfaceStyle(surface = ColorSpec(fixed = "#F2E9D8"))) =
        StyleConfig.EMPTY.with(id, style).withOwn(id, true)

    // What Styles.resolve gets for a pale surface drawn at `alpha`.
    private fun text(
        id: SurfaceId,
        config: StyleConfig = picked(id),
        prefs: LauncherPrefs = LauncherPrefs(),
        alpha: Float = 1f,
        night: Boolean = true
    ): Int? = PickedPlate.textFor(config, prefs, id, night, white)?.invoke(pale, alpha)

    @Test
    fun aPickedBackgroundGetsTextThatReadsOnIt() {
        for (id in PickedPlate.SURFACES) {
            for (night in listOf(true, false)) {
                val on = PickedPlate.textFor(picked(id), LauncherPrefs(), id, night, white)
                assertEquals(Styles.DARK_TEXT, on?.invoke(pale, 1f), "$id, night $night")
                assertEquals(white, on?.invoke(dark, 1f), "$id, night $night")
            }
        }
    }

    @Test
    fun withNoBackgroundPickedTheTextIsTheDefault() {
        for (id in PickedPlate.SURFACES) {
            assertNull(text(id, config = StyleConfig.EMPTY), "$id")
            assertNull(text(id, config = picked(id, SurfaceStyle(alpha = 1f, minContrast = 40))), "$id")
        }
    }

    @Test
    fun aPickedTextColorIsLeftAlone() {
        val both = SurfaceStyle(surface = ColorSpec(fixed = "#F2E9D8"), text = ColorSpec(fixed = "#FFFFFF"))
        for (id in PickedPlate.SURFACES) assertNull(text(id, config = picked(id, both)), "$id")
    }

    @Test
    fun aFaintBackgroundLeavesTheTextToWhatIsBehindIt() {
        val faint = SurfaceStyle(surface = ColorSpec(fixed = "#F2E9D8"), alpha = 0.3f)
        for (id in PickedPlate.SURFACES) assertNull(text(id, config = picked(id, faint), alpha = 0.3f), "$id")
    }

    @Test
    fun aBarThatDrawsNoBackgroundKeepsItsText() {
        val glass = IconGlass.CLEAR.name
        val home = listOf(
            DesktopSearchBarConfig(wireframe = true),
            DesktopSearchBarConfig(glass = glass),
            // Its own opacity, while the style sets none.
            DesktopSearchBarConfig(alpha = 0.2f)
        )
        for (bar in home) {
            val prefs = LauncherPrefs(search = SearchPrefs(searchBarConfig = SearchBarConfig(desktop = bar).encode()))
            assertNull(text(SurfaceId.SEARCH_BAR, prefs = prefs), "$bar")
        }
        for (bar in listOf(DrawerSearchBarConfig(filled = false), DrawerSearchBarConfig(glass = glass))) {
            val prefs = LauncherPrefs(search = SearchPrefs(searchBarConfig = SearchBarConfig(drawer = bar).encode()))
            assertNull(text(SurfaceId.DRAWER_SEARCH_BAR, prefs = prefs), "$bar")
        }
    }

    @Test
    fun aDrawerDockWithoutItsPanelKeepsItsText() {
        val prefs = LauncherPrefs(
            drawer = DrawerPrefs(drawerExtras = DrawerExtras(dock = DrawerDock(background = false)).encode())
        )
        assertNull(text(SurfaceId.DRAWER_DOCK, prefs = prefs))
    }

    // Every preset that colours one of these without a text colour does so
    // faintly, so each looks as it did.
    @Test
    fun noPresetChanges() {
        for (preset in ColorPreset.entries) {
            val prefs = ColorPresets.onPlain(preset)
            val config = StyleConfig.decode(prefs.colors.styleConfig)
            val looks = PickedPlate.SURFACES.flatMap { id -> listOf(true, false).map { night -> id to night } }
            for ((id, night) in looks) {
                val default = if (id == SurfaceId.DOCK) prefs.dock.dockBgOpacity else 1f
                val alpha = MaterialOverrides.worn(config, id).inMode(night).alpha ?: default
                assertNull(text(id, config, prefs, alpha = alpha, night = night), "$preset, $id, night $night")
            }
        }
    }
}
