package com.jwlei.nebula.data

import kotlin.test.Test
import kotlin.test.assertEquals

class GlassPrefsTest {

    @Test
    fun switchingTheFolderGlassOnBlursItAtHalf() {
        val off = LauncherPrefs(
            folders = FolderPrefs(folderGlass = IconGlass.OFF, folderGlassFrost = 40, folderGlassBlur = 0)
        )
        val on = applied(off, on = true, blurs = true)
        assertEquals(IconGlass.CLEAR, on.folders.folderGlass)
        assertEquals(Pref.BG_BLUR_MAX / 2, on.folders.folderGlassBlur)
        assertEquals(40, on.folders.folderGlassFrost)
    }

    @Test
    fun withoutBlurItIsFullyFrostedInstead() {
        val off = LauncherPrefs(
            folders = FolderPrefs(folderGlass = IconGlass.OFF, folderGlassFrost = 40, folderGlassBlur = 0)
        )
        val on = applied(off, on = true, blurs = false)
        assertEquals(IconGlass.CLEAR, on.folders.folderGlass)
        assertEquals(PaneGlass.FROST_MAX, on.folders.folderGlassFrost)
        assertEquals(0, on.folders.folderGlassBlur)
    }

    // G3: the colour sheet's Solid and Glass on a bar: Glass keeps the
    // frost it had, Solid keeps it for next time.
    @Test
    fun aBarsGlassGoesOnAndOffKeepingItsFrost() {
        val bar = com.jwlei.nebula.ui.DesktopSearchBarConfig()
            .withGlass(PaneGlass.Stored(IconGlass.OFF, 30, ""))
        val glass = bar.withGlass(PaneGlass.edit(bar.glassStored, on = true))
        assertEquals(30, glass.pane?.frost)
        val solid = glass.withGlass(PaneGlass.edit(glass.glassStored, on = false))
        assertEquals(null, solid.pane)
        assertEquals(30, solid.glassStored.frost)
    }

    @Test
    fun otherChangesLeaveBlurAndFrostAlone() {
        val glass = LauncherPrefs(
            folders = FolderPrefs(folderGlass = IconGlass.CLEAR, folderGlassFrost = 40, folderGlassBlur = 20)
        )
        val frost = PaneGlass.edit(GlassPrefs.folderStored(glass), frost = 60)
        val edited = LauncherPreferences.applied(glass, GlassPrefs.folderEditWrites(glass, frost, blurs = true))
        assertEquals(60, edited.folders.folderGlassFrost)
        assertEquals(20, edited.folders.folderGlassBlur)

        val off = applied(glass, on = false, blurs = true)
        assertEquals(IconGlass.OFF, off.folders.folderGlass)
        assertEquals(40, off.folders.folderGlassFrost)
        assertEquals(20, off.folders.folderGlassBlur)
    }

    private fun applied(prefs: LauncherPrefs, on: Boolean, blurs: Boolean): LauncherPrefs {
        val stored = PaneGlass.edit(GlassPrefs.folderStored(prefs), on = on)
        return LauncherPreferences.applied(prefs, GlassPrefs.folderEditWrites(prefs, stored, blurs))
    }
}
