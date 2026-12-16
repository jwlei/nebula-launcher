package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.LabelConfig
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelOverride
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing
import com.supernova.launcher.ui.theme.SurfaceStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// Switching an override on changes nothing in sight: it starts from what is
// drawn, whatever it kept from before, and Undo brings what it kept back.
class OverrideStartTest {

    private val blue = SurfaceStyle(surface = ColorSpec(fixed = "#FF0000FF"), alpha = 0.6f, borderWidth = 2)
    private val red = SurfaceStyle(surface = ColorSpec(fixed = "#FFFF0000"), alpha = 0.9f)

    private fun on(prefs: LauncherPrefs, start: OverrideStart.Switch) = LauncherPreferences.applied(prefs, start.writes)

    private fun drawn(prefs: LauncherPrefs, id: SurfaceId) =
        MaterialSurfaces.drawn(StyleConfig.decode(prefs.styleConfig), prefs, night = true).getValue(id)

    // The dock follows the panels' blue, and kept a red of its own.
    private val following = LauncherPrefs(
        styleConfig = StyleConfig(
            surfaces = mapOf(SurfaceId.DOCK to red),
            general = mapOf(SurfaceGroup.PANELS to blue),
            own = emptySet()
        ).encode()
    )

    @Test
    fun aSurfaceStartsAsItIsDrawnAndUndoBringsBackItsOwn() {
        val start = OverrideStart.surface(following, SurfaceId.DOCK)
        val switched = on(following, start)

        assertEquals(drawn(following, SurfaceId.DOCK), drawn(switched, SurfaceId.DOCK))
        val undone = LauncherPreferences.applied(switched, assertNotNull(start.undo)(switched))
        assertEquals(red, drawn(undone, SurfaceId.DOCK))
        assertEquals(true, SurfaceRows.isOwn(undone, SurfaceId.DOCK))
    }

    @Test
    fun underMaterialYouItKeepsItsLookToo() {
        val material = following.copy(
            styleConfig = StyleConfig.decode(following.styleConfig).copy(material = true).encode()
        )
        val switched = on(material, OverrideStart.surface(material, SurfaceId.DOCK))
        assertEquals(drawn(material, SurfaceId.DOCK), drawn(switched, SurfaceId.DOCK))
    }

    // Its corners are its shape, set on its page whatever colours it.
    @Test
    fun aFolderKeepsItsCorners() {
        val corners = listOf(4f, 4f, 20f, 20f)
        val prefs = LauncherPrefs(
            styleConfig = StyleConfig(
                surfaces = mapOf(SurfaceId.FOLDER to SurfaceStyle(cornerRadii = corners)),
                general = mapOf(SurfaceGroup.WINDOWS to blue),
                own = emptySet()
            ).encode()
        )
        val switched = on(prefs, OverrideStart.surface(prefs, SurfaceId.FOLDER))
        assertEquals(corners, StyleConfig.decode(switched.styleConfig).styleFor(SurfaceId.FOLDER).cornerRadii)
    }

    @Test
    fun nothingKeptOffersNoUndo() {
        val prefs = LauncherPrefs(
            styleConfig = StyleConfig(general = mapOf(SurfaceGroup.PANELS to blue), own = emptySet()).encode()
        )
        assertNull(OverrideStart.surface(prefs, SurfaceId.DOCK).undo)
    }

    @Test
    fun labelsStartAsTheOnesTheyInherit() {
        val kept = LabelOverride(size = 16, shadow = true, off = true)
        val prefs = LauncherPrefs(
            labelSize = 12,
            labelConfig = LabelConfig().with(LabelContext.DOCK, kept).encode()
        )
        val start = OverrideStart.labels(prefs, LabelContext.DOCK)
        val switched = on(prefs, start)

        assertEquals(12, LabelConfig.decode(switched.labelConfig).of(LabelContext.DOCK).size)
        val single = { p: LauncherPrefs -> LabelStyler.singleLineFor(LabelContext.DOCK, p) }
        assertEquals(single(prefs), single(switched))
        val undone = LauncherPreferences.applied(switched, assertNotNull(start.undo)(switched))
        assertEquals(kept.copy(off = false), LabelConfig.decode(undone.labelConfig).of(LabelContext.DOCK))
    }

    @Test
    fun searchByIndexStartsFromTheDrawerAsItIsNow() {
        val drawer = LauncherPrefs(drawerColumns = 6)
        val kept = IndexApps.with(IndexApps.withOwn(drawer.copy(drawerColumns = 3), true)) { copy(own = false) }
            .copy(drawerColumns = 6)
        val start = OverrideStart.index(kept)
        val switched = on(kept, start)

        assertEquals(6, assertNotNull(IndexApps.of(switched)).columns)
        val undone = LauncherPreferences.applied(switched, assertNotNull(start.undo)(switched))
        assertEquals(3, assertNotNull(IndexApps.of(undone)).columns)
        assertEquals(true, SurfaceSpacing.of(undone, SurfaceId.INDEX).apps?.own)
    }

    @Test
    fun anIconSizeStartsAtTheHomeScreens() {
        val prefs = LauncherPrefs(iconScale = 1.2f, dockIconScale = 0.8f, dockMatchDesktop = true)
        val start = OverrideStart.scale(prefs, OverrideStart.Scale.DOCK)
        val switched = on(prefs, start)

        assertEquals(false to 1.2f, switched.dockMatchDesktop to switched.dockIconScale)
        val undone = LauncherPreferences.applied(switched, assertNotNull(start.undo)(switched))
        assertEquals(0.8f, undone.dockIconScale)
    }
}
