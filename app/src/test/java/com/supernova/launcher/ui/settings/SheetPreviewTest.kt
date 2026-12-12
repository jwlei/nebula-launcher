package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.SearchBarPlacement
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
        val prefs = LauncherPrefs(dockBgStyle = DockBgStyle.NONE)
        listOf(false, true).forEach { general ->
            assertEquals(
                DockBgStyle.ROUNDED, SheetPreview.shownFor(prefs, PreviewKind.DOCK, general).dockBgStyle
            )
        }
    }

    @Test
    fun aDockWithABackgroundIsLeftAsItIs() {
        val prefs = LauncherPrefs(dockBgStyle = DockBgStyle.SQUARE)
        assertSame(prefs, SheetPreview.shownFor(prefs, PreviewKind.DOCK, general = true))
    }

    @Test
    fun theGeneralBarStyleShowsAPlainBarWhenTheHomeBarIsOff() {
        val off = SearchBarPrefs.withDesktopBar(LauncherPrefs()) {
            it.copy(placement = SearchBarPlacement.NONE.name, wireframe = true)
        }
        val shown = SheetPreview.shownFor(off, PreviewKind.SEARCH_BAR, general = true)

        assertNotEquals(SearchBarPlacement.NONE, placement(shown))
        assertEquals(false, SearchBarPrefs.desktopBar(shown).wireframe)
        assertSame(off, SheetPreview.shownFor(off, PreviewKind.SEARCH_BAR, general = false))
    }
}
