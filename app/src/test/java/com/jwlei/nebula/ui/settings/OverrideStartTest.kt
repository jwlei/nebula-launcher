package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.IconPrefs
import com.jwlei.nebula.data.LabelPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.IndexApps
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelOverride
import com.jwlei.nebula.ui.theme.ColorSpec
import com.jwlei.nebula.ui.theme.MaterialSurfaces
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import com.jwlei.nebula.ui.theme.SurfaceStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// Switching an override on brings back what it had when it was switched off,
// with no bar. With nothing of its own from before it changes nothing in
// sight: it starts from what is drawn.
class OverrideStartTest {

    private val blue = SurfaceStyle(surface = ColorSpec(fixed = "#FF0000FF"), alpha = 0.6f, borderWidth = 2)
    private val red = SurfaceStyle(surface = ColorSpec(fixed = "#FFFF0000"), alpha = 0.9f)

    private fun on(prefs: LauncherPrefs, start: OverrideStart.Switch) = LauncherPreferences.applied(prefs, start.writes)

    private fun drawn(prefs: LauncherPrefs, id: SurfaceId) =
        MaterialSurfaces.drawn(StyleConfig.decode(prefs.colors.styleConfig), prefs, night = true).getValue(id)

    // The dock follows the panels' blue, and kept a red of its own.
    private val following = LauncherPrefs(
        colors = ColorPrefs(
            styleConfig = StyleConfig(
                surfaces = mapOf(SurfaceId.DOCK to red),
                general = mapOf(SurfaceGroup.PANELS to blue),
                own = emptySet()
            ).encode()
        )
    )

    // A style stored but never switched off by hand is no one's custom
    // style: it starts from what is drawn, as with none stored.
    @Test
    fun aSurfaceNeverSwitchedOffStartsAsItIsDrawn() {
        val switched = on(following, OverrideStart.surface(following, SurfaceId.DOCK))

        assertEquals(drawn(following, SurfaceId.DOCK), drawn(switched, SurfaceId.DOCK))
        assertEquals(true, SurfaceRows.isOwn(switched, SurfaceId.DOCK))
    }

    // Switched off by hand (kept), the dock's red is what it wears again.
    private val switchedOff = following.withColors {
        copy(styleConfig = StyleConfig.decode(following.colors.styleConfig).copy(kept = setOf(SurfaceId.DOCK)).encode())
    }

    @Test
    fun aSurfaceSwitchedOffByHandWearsItsOwnAgain() {
        val start = OverrideStart.surface(switchedOff, SurfaceId.DOCK)
        val switched = on(switchedOff, start)

        assertEquals(red, drawn(switched, SurfaceId.DOCK))
        assertEquals(true, SurfaceRows.isOwn(switched, SurfaceId.DOCK))
        assertEquals(emptySet(), StyleConfig.decode(switched.colors.styleConfig).kept)
    }

    // Same look as, picked before it was switched off, is on again with it.
    @Test
    fun theSurfacePickedForItComesBackToo() {
        val picked = switchedOff.withColors {
            copy(
                styleConfig = StyleConfig.decode(switchedOff.colors.styleConfig)
                    .copy(sameAs = mapOf(SurfaceId.DOCK to SurfaceId.POPUP)).encode()
            )
        }
        val start = OverrideStart.surface(picked, SurfaceId.DOCK)
        val switched = on(picked, start)
        assertEquals(SurfaceId.POPUP, StyleConfig.decode(switched.colors.styleConfig).sameAs[SurfaceId.DOCK])
    }

    @Test
    fun underMaterialYouItKeepsItsLookToo() {
        val material = following.withColors {
            copy(styleConfig = StyleConfig.decode(following.colors.styleConfig).copy(material = true).encode())
        }
        val switched = on(material, OverrideStart.surface(material, SurfaceId.DOCK))
        assertEquals(drawn(material, SurfaceId.DOCK), drawn(switched, SurfaceId.DOCK))
    }

    // Its corners are its shape, set on its page whatever colours it.
    @Test
    fun aFolderKeepsItsCorners() {
        val corners = listOf(4f, 4f, 20f, 20f)
        val prefs = LauncherPrefs(
            colors = ColorPrefs(
                styleConfig = StyleConfig(
                    surfaces = mapOf(SurfaceId.FOLDER to SurfaceStyle(cornerRadii = corners)),
                    general = mapOf(SurfaceGroup.WINDOWS to blue),
                    own = emptySet()
                ).encode()
            )
        )
        val switched = on(prefs, OverrideStart.surface(prefs, SurfaceId.FOLDER))
        assertEquals(corners, StyleConfig.decode(switched.colors.styleConfig).styleFor(SurfaceId.FOLDER).cornerRadii)
    }

    @Test
    fun labelsNeverSetStartAsTheOnesTheyInherit() {
        val prefs = LauncherPrefs(labels = LabelPrefs(labelSize = 12))
        val start = OverrideStart.labels(prefs, LabelContext.DOCK)
        assertEquals(12, LabelConfig.decode(on(prefs, start).labels.labelConfig).of(LabelContext.DOCK).size)
    }

    // Nebula: from there on the home screen's shadow changes without it.
    @Test
    fun labelsOfTheirOwnKeepTheShadowTheyStartedWith() {
        val prefs = LauncherPrefs(
            labels = LabelPrefs(labelShadow = true, labelShadowColor = "#FF112233", labelShadowStrength = 80)
        )
        val own = LabelConfig.decode(on(prefs, OverrideStart.labels(prefs, LabelContext.DRAWER)).labels.labelConfig)
            .of(LabelContext.DRAWER)
        assertEquals(listOf<Any?>(true, "#FF112233", 80), listOf(own.shadow, own.shadowColor, own.shadowStrength))
    }

    @Test
    fun labelsComeBackAsTheyWere() {
        val kept = LabelOverride(size = 16, shadow = true, off = true)
        val prefs = LauncherPrefs(
            labels = LabelPrefs(
                labelSize = 12,
                labelConfig = LabelConfig().with(LabelContext.DOCK, kept).encode()
            )
        )
        val start = OverrideStart.labels(prefs, LabelContext.DOCK)
        val switched = on(prefs, start)

        assertEquals(kept.copy(off = false), LabelConfig.decode(switched.labels.labelConfig).of(LabelContext.DOCK))
    }

    @Test
    fun searchByIndexHasItsLayoutAgain() {
        val drawer = LauncherPrefs(drawer = DrawerPrefs(drawerColumns = 6))
        val kept = IndexApps.with(
            IndexApps.withOwn(drawer.withDrawer { copy(drawerColumns = 3) }, true)
        ) { copy(own = false) }
            .withDrawer { copy(drawerColumns = 6) }
        val start = OverrideStart.index(kept)
        val switched = on(kept, start)

        assertEquals(3, assertNotNull(IndexApps.of(switched)).columns)
        assertEquals(true, SurfaceSpacing.of(switched, SurfaceId.INDEX).apps?.own)
    }

    // Whatever the drawer goes by, and whether or not one was picked.
    @Test
    fun searchByIndexKeepsTheOrderUnderItsLetters() {
        for (drawers in DrawerSort.entries) for (picked in DrawerSort.entries + null) {
            val prefs = IndexApps.with(LauncherPrefs(drawer = DrawerPrefs(drawerSort = drawers, drawerColumns = 6))) {
                copy(letterSort = picked, first = 2)
            }
            val switched = on(prefs, OverrideStart.index(prefs))

            assertEquals(IndexApps.letterOrder(prefs), IndexApps.letterOrder(switched), "$drawers, $picked")
            assertEquals(2 to 6, assertNotNull(IndexApps.of(switched)).let { it.first to it.columns })
        }
    }

    @Test
    fun anIconSizeSetBeforeIsBack() {
        val prefs = LauncherPrefs(
            icons = IconPrefs(iconScale = 1.2f), dock = DockPrefs(dockIconScale = 0.8f, dockMatchDesktop = true)
        )
        val start = OverrideStart.scale(prefs, OverrideStart.Scale.DOCK)
        val switched = on(prefs, start)

        assertEquals(false to 0.8f, switched.dock.dockMatchDesktop to switched.dock.dockIconScale)
    }

    // The pref's default is no size anyone set: nothing to go back to.
    @Test
    fun anIconSizeNeverSetStartsAtTheHomeScreens() {
        val prefs = LauncherPrefs(icons = IconPrefs(iconScale = 1.2f), dock = DockPrefs(dockMatchDesktop = true))
        val start = OverrideStart.scale(prefs, OverrideStart.Scale.DOCK)
        val switched = on(prefs, start)

        assertEquals(false to 1.2f, switched.dock.dockMatchDesktop to switched.dock.dockIconScale)
    }
}
