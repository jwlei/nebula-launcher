package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DrawerSearchShow
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.isShown
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.withShown
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertSame

// A colour sheet's preview always has the surface on it, whatever the home
// screen is set to: a colour or opacity picked there must show.
class SheetPreviewTest {

    private fun placement(prefs: LauncherPrefs) =
        SearchBarPlacement.fromName(SearchBarPrefs.desktopBar(prefs).placement)

    @Test
    fun aDockWithoutABackgroundGetsOne() {
        val prefs = LauncherPrefs(dock = DockPrefs(dockBgStyle = DockBgStyle.NONE))
        listOf(false, true).forEach { general ->
            assertEquals(
                DockBgStyle.ROUNDED, SheetPreview.shownFor(prefs, SurfaceId.DOCK, general).dock.dockBgStyle
            )
        }
    }

    @Test
    fun aDockWithABackgroundIsLeftAsItIs() {
        val prefs = LauncherPrefs(dock = DockPrefs(dockBgStyle = DockBgStyle.SQUARE))
        assertSame(prefs, SheetPreview.shownFor(prefs, SurfaceId.DOCK, general = true))
    }

    @Test
    fun theGeneralBarStyleShowsAPlainBarWhenTheHomeBarIsOff() {
        val off = SearchBarPrefs.withDesktopBar(LauncherPrefs()) {
            it.copy(placement = SearchBarPlacement.NONE.name, wireframe = true)
        }
        val shown = SheetPreview.shownFor(off, SurfaceId.SEARCH_BAR, general = true)

        assertNotEquals(SearchBarPlacement.NONE, placement(shown))
        assertEquals(false, SearchBarPrefs.desktopBar(shown).wireframe)
        assertSame(off, SheetPreview.shownFor(off, SurfaceId.SEARCH_BAR, general = false))
    }

    @Test
    fun theDrawerBarsSheetShowsTheBarWhenTheDrawerHasNone() {
        val off = SearchBarPrefs.withDrawerBar(
            LauncherPrefs(drawer = DrawerPrefs(drawerSearchShow = DrawerSearchShow.INDEX))
        ) {
            it.withShown(false)
        }
        val shown = SheetPreview.shownFor(off, SurfaceId.DRAWER_SEARCH_BAR, general = false)

        assertEquals(true, SearchBarPrefs.drawerBar(shown).isShown)
        assertEquals(true, shown.drawer.drawerSearchShow.field)
        assertSame(off, SheetPreview.shownFor(off, SurfaceId.DRAWER, general = false))
    }
}
