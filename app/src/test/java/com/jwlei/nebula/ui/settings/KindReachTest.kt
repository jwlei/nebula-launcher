package com.jwlei.nebula.ui.settings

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

// Which parts a change to a kind's style on Theme shows on.
class KindReachTest {

    private fun reach(
        style: StyleConfig, group: SurfaceGroup, dock: DockBgStyle = DockBgStyle.ROUNDED, list: Boolean = false
    ) = KindReach.of(
        LauncherPrefs(colors = ColorPrefs(styleConfig = style.encode()), dock = DockPrefs(dockBgStyle = dock)),
        group, list
    )

    @Test
    fun allFollowUntilOneHasItsOwn() {
        val none = reach(StyleConfig(), SurfaceGroup.PANELS)
        assertEquals(listOf(SurfaceId.DOCK, SurfaceId.DRAWER), none.follows)
        assertEquals(emptyList(), none.own)

        val dock = reach(StyleConfig().withOwn(SurfaceId.DOCK, true), SurfaceGroup.PANELS)
        assertEquals(listOf(SurfaceId.DRAWER), dock.follows)
        assertEquals(listOf(SurfaceId.DOCK), dock.own)
    }

    // A border of its own leaves the colors the kind's; another part's look doesn't.
    @Test
    fun anOwnBorderFollowsAndAnotherPartsLookDoesNot() {
        val style = StyleConfig().withBorder(SurfaceId.POPUP, OwnBorder(width = 2))
            .withSameAs(SurfaceId.FOLDER, SurfaceId.DOCK)
        val windows = reach(style, SurfaceGroup.WINDOWS)

        assertEquals(listOf(SurfaceId.POPUP, SurfaceId.CARDS, SurfaceId.INDEX_TILE), windows.follows)
        assertEquals(listOf(SurfaceId.FOLDER), windows.own)
    }

    @Test
    fun aDockWithoutABackgroundIsNamedApart() {
        val panels = reach(StyleConfig(), SurfaceGroup.PANELS, DockBgStyle.NONE)

        assertEquals(listOf(SurfaceId.DOCK), panels.bare)
        assertEquals(listOf(SurfaceId.DRAWER), panels.follows)
    }

    @Test
    fun theListsPartsCountWhileItIsOnTheHomeScreen() {
        assertEquals(
            listOf(SurfaceId.DOCK, SurfaceId.DRAWER, SurfaceId.LIST_PANEL),
            reach(StyleConfig(), SurfaceGroup.PANELS, list = true).follows
        )
    }
}
