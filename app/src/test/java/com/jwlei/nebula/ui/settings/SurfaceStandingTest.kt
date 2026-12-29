package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.theme.OwnBorder
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.withBorder
import com.jwlei.nebula.ui.theme.withSameAs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What a surface's rows say of whose look it has: on the Theme page
// (SurfaceStanding), and on its own page while it is drawn as another
// (SameLook).
class SurfaceStandingTest {

    private fun prefs(style: StyleConfig, dock: DockBgStyle = DockBgStyle.ROUNDED) =
        LauncherPrefs(colors = ColorPrefs(styleConfig = style.encode()), dock = DockPrefs(dockBgStyle = dock))

    private val asDock = StyleConfig().withSameAs(SurfaceId.POPUP, SurfaceId.DOCK)

    @Test
    fun eachWayToGetALookIsToldApart() {
        val popup = SurfaceId.POPUP
        val bordered = StyleConfig().withBorder(popup, OwnBorder(width = 2))

        assertEquals(SurfaceStanding.FOLLOWS, SurfaceStanding.of(prefs(StyleConfig()), popup))
        assertEquals(SurfaceStanding.OWN_BORDER, SurfaceStanding.of(prefs(bordered), popup))
        assertEquals(SurfaceStanding.OWN, SurfaceStanding.of(prefs(StyleConfig().withOwn(popup, true)), popup))
        assertEquals(SurfaceStanding.SAME_LOOK, SurfaceStanding.of(prefs(asDock), popup))
    }

    // Whatever style it has, there is nothing on the dock to wear it.
    @Test
    fun aDockWithoutABackgroundSaysSo() {
        listOf(StyleConfig(), StyleConfig().withOwn(SurfaceId.DOCK, true)).forEach { style ->
            assertEquals(
                SurfaceStanding.NO_BACKGROUND,
                SurfaceStanding.of(prefs(style, DockBgStyle.NONE), SurfaceId.DOCK)
            )
        }
        assertEquals(
            SurfaceStanding.FOLLOWS,
            SurfaceStanding.of(prefs(StyleConfig(), DockBgStyle.NONE), SurfaceId.DRAWER)
        )
    }

    @Test
    fun aTapLandsOnTheRowThatDecides() {
        fun landing(standing: SurfaceStanding) = standing.landing(SurfaceId.DOCK, R.string.surface_colors)

        assertEquals(R.string.own_style_switch, landing(SurfaceStanding.FOLLOWS))
        assertEquals(R.string.own_style_switch, landing(SurfaceStanding.OWN_BORDER))
        assertEquals(R.string.surface_colors, landing(SurfaceStanding.OWN))
        assertEquals(R.string.surface_same_as_dock, landing(SurfaceStanding.SAME_LOOK))
        assertEquals(R.string.dock_bg_style, landing(SurfaceStanding.NO_BACKGROUND))
    }

    // Drawn as another surface, what its own rows set is not drawn: they
    // lead to the row that picks the other. The Theme page's never do.
    @Test
    fun aRowWaitsWhileAnotherSurfacesLookIsWorn() {
        fun row() = SettingItem.Row(R.string.border_thickness, onClick = {})
        val own = prefs(StyleConfig().withOwn(SurfaceId.POPUP, true))
        val waiting = row().unlessSameLook(SurfaceId.POPUP)

        assertEquals(R.string.surface_same_as_popup, waiting.waitingOn(prefs(asDock)))
        assertNull(waiting.waitingOn(own))
        assertNull(row().unlessSameLook(SurfaceId.POPUP, SurfaceGroup.WINDOWS).waitingOn(prefs(asDock)))
    }
}
