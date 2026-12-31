package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.MenuPrefs
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.ui.backdrop.BackdropStrength
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Each kind of surface has a general style its surfaces follow until one
// is given its own (StyleConfig.own). A config from before has no general
// styles, and every surface it styled keeps that style.
class GeneralStyleTest {

    private val red = SurfaceStyle(surface = ColorSpec(fixed = "#FFFF0000"))
    private val blue = SurfaceStyle(surface = ColorSpec(fixed = "#FF0000FF"))

    @Test
    fun aSurfaceStyledBeforeKeepsItsStyle() {
        val old = StyleConfig.EMPTY.with(SurfaceId.DOCK, red)

        assertTrue(old.isOwn(SurfaceId.DOCK))
        assertFalse(old.isOwn(SurfaceId.DRAWER))
        assertEquals(red, StyleConfig.decode(old.encode()).effective(SurfaceId.DOCK))
    }

    @Test
    fun aSurfaceFollowsItsKindsGeneralStyleOnly() {
        val config = StyleConfig.EMPTY.withGeneral(SurfaceGroup.PANELS, blue)

        assertEquals(blue, config.effective(SurfaceId.DRAWER))
        assertEquals(SurfaceStyle(), config.effective(SurfaceId.POPUP))
        // The home screen's tint belongs to no kind: always its own.
        assertTrue(config.isOwn(SurfaceId.HOME))
    }

    @Test
    fun switchingOwnOnStartsFromTheGeneralStyleAndOffKeepsIt() {
        val general = StyleConfig.EMPTY.withGeneral(SurfaceGroup.WINDOWS, blue.copy(blur = 40))

        val own = general.withOwn(SurfaceId.POPUP, true)
        // The blur is the surface's own pref, not part of its style.
        assertEquals(blue, own.effective(SurfaceId.POPUP))

        val edited = own.with(SurfaceId.POPUP, red).withOwn(SurfaceId.POPUP, false)
        assertEquals(blue.copy(blur = 40), edited.effective(SurfaceId.POPUP))
        // Kept for when it is switched back.
        assertEquals(red, edited.withOwn(SurfaceId.POPUP, true).effective(SurfaceId.POPUP))
    }

    @Test
    fun switchingOneOffLeavesTheOthersOwn() {
        val config = StyleConfig.EMPTY.with(SurfaceId.DOCK, red).with(SurfaceId.FOLDER, red)
            .withOwn(SurfaceId.DOCK, false)

        assertFalse(config.isOwn(SurfaceId.DOCK))
        assertTrue(config.isOwn(SurfaceId.FOLDER))
        assertEquals(config, StyleConfig.decode(config.encode()))
    }

    @Test
    fun theGeneralBlurTakesOverWhileASurfaceFollowsIt() {
        val config = StyleConfig.EMPTY.withGeneral(SurfaceGroup.PANELS, SurfaceStyle(blur = 0))
        val prefs = LauncherPrefs(
            dock = DockPrefs(dockBgBlur = 300), colors = ColorPrefs(styleConfig = config.encode())
        )

        // Off in the general style means off, whatever the dock's own says.
        assertEquals(0, BackdropStrength.of(prefs, SurfaceId.DOCK))

        val own = prefs.withColors { copy(styleConfig = config.withOwn(SurfaceId.DOCK, true).encode()) }
        assertEquals(300, BackdropStrength.of(own, SurfaceId.DOCK))
    }

    @Test
    fun aGeneralStyleWithoutABlurLeavesTheSurfacesOwn() {
        val config = StyleConfig.EMPTY.withGeneral(SurfaceGroup.PANELS, blue)
        val prefs = LauncherPrefs(
            dock = DockPrefs(dockBgBlur = 300), colors = ColorPrefs(styleConfig = config.encode())
        )

        assertEquals(300, BackdropStrength.of(prefs, SurfaceId.DOCK))
    }

    @Test
    fun aGeneralSheetNeverSaysOffWhileASurfaceFollowingItBlurs() {
        val prefs = LauncherPrefs(drawer = DrawerPrefs(drawerBgBlur = 120))
        assertEquals(120, BackdropStrength.of(prefs, SurfaceGroup.PANELS))

        // Nor counts one with a style of its own, and Off once set is off.
        val own = StyleConfig.EMPTY.withOwn(SurfaceId.DRAWER, true)
        assertEquals(0, BackdropStrength.of(prefs.withColors { copy(styleConfig = own.encode()) }, SurfaceGroup.PANELS))
        val off = BackdropStrength.shown(prefs, SurfaceId.DOCK, 0)
        assertEquals(0, BackdropStrength.of(off, SurfaceGroup.PANELS))
        assertEquals(0, BackdropStrength.of(off, SurfaceId.DRAWER))
    }

    @Test
    fun aBlurBeingPickedShowsWhereverTheSurfaceTakesItFrom() {
        val general = StyleConfig.EMPTY.withGeneral(SurfaceGroup.PANELS, blue.copy(blur = 200))
        listOf(general, general.withOwn(SurfaceId.DOCK, true)).forEach { config ->
            val prefs = LauncherPrefs(
                dock = DockPrefs(dockBgBlur = 300), colors = ColorPrefs(styleConfig = config.encode())
            )
            listOf(0, 50).forEach {
                assertEquals(it, BackdropStrength.of(BackdropStrength.shown(prefs, SurfaceId.DOCK, it), SurfaceId.DOCK))
            }
        }
    }

    // Search by index is drawn as the App drawer until it has its own style,
    // whichever style the drawer has itself.
    @Test
    fun searchByIndexFollowsTheDrawer() {
        val general = StyleConfig.EMPTY.withGeneral(SurfaceGroup.PANELS, blue)
        assertFalse(general.isOwn(SurfaceId.INDEX))
        assertEquals(blue, general.effective(SurfaceId.INDEX))

        val drawerOwn = general.with(SurfaceId.DRAWER, red).withOwn(SurfaceId.DRAWER, true)
        assertEquals(red, drawerOwn.effective(SurfaceId.INDEX))
    }

    @Test
    fun searchByIndexStartsItsOwnStyleFromTheDrawersAndKeepsIt() {
        val own = StyleConfig.EMPTY.with(SurfaceId.DRAWER, red).withOwn(SurfaceId.INDEX, true)
        assertEquals(red, own.effective(SurfaceId.INDEX))

        // Its colour and the drawer's no longer move together, and switching
        // another surface leaves it its own.
        val edited = own.with(SurfaceId.INDEX, blue).withOwn(SurfaceId.DOCK, true)
        assertEquals(blue, edited.effective(SurfaceId.INDEX))
        assertEquals(red, edited.effective(SurfaceId.DRAWER))
        assertEquals(edited, StyleConfig.decode(edited.encode()))

        assertEquals(red, edited.withOwn(SurfaceId.INDEX, false).effective(SurfaceId.INDEX))
    }

    @Test
    fun searchByIndexBlursAsTheDrawerUntilItsOwnBlurIsSet() {
        val own = LauncherPrefs(
            drawer = DrawerPrefs(
                drawerBgBlur = 120
            ),
            colors = ColorPrefs(
                styleConfig = StyleConfig.EMPTY.withOwn(SurfaceId.INDEX, true).encode()
            )
        )
        assertEquals(120, BackdropStrength.of(own, SurfaceId.INDEX))

        val set = BackdropStrength.shown(own, SurfaceId.INDEX, 0)
        assertEquals(0, BackdropStrength.of(set, SurfaceId.INDEX))
        assertEquals(120, BackdropStrength.of(set, SurfaceId.DRAWER))

        // Switched back, the drawer's again, its own kept.
        val config = StyleConfig.decode(set.colors.styleConfig).withOwn(SurfaceId.INDEX, false)
        assertEquals(120, BackdropStrength.of(set.withColors { copy(styleConfig = config.encode()) }, SurfaceId.INDEX))
    }

    // Its letters' buttons are one of the Windows and menus, blur and all.
    @Test
    fun theIndexButtonsFollowWindowsAndMenus() {
        val config = StyleConfig.EMPTY.withGeneral(SurfaceGroup.WINDOWS, blue.copy(blur = 40))
        val prefs = LauncherPrefs(
            menu = MenuPrefs(popupBgBlur = 90), colors = ColorPrefs(styleConfig = config.encode())
        )
        assertEquals(40, BackdropStrength.of(prefs, SurfaceId.INDEX_TILE))
        assertEquals(90, BackdropStrength.of(LauncherPrefs(menu = MenuPrefs(popupBgBlur = 90)), SurfaceId.INDEX_TILE))

        // Their own style starts as they were, the blur too.
        val own = config.withOwn(SurfaceId.INDEX_TILE, true)
        assertEquals(blue.copy(blur = 40), own.effective(SurfaceId.INDEX_TILE))
    }

    @Test
    fun onlyAGeneralStylesBlurIsLeftOutOfWhatAPreviewIsRebuiltFor() {
        val plain = StyleConfig.EMPTY.withGeneral(SurfaceGroup.PANELS, blue)
        assertEquals(plain, plain.withGeneral(SurfaceGroup.PANELS, blue.copy(blur = 40)).withoutBlurs())
        assertEquals(
            StyleConfig.EMPTY,
            StyleConfig.EMPTY.withGeneral(SurfaceGroup.PANELS, SurfaceStyle(blur = 40)).withoutBlurs()
        )
    }

    // The A-Z list is coloured a level at a time: all of it as a panel, the
    // apps on that as a window, and each on its own once it is given a style.
    @Test
    fun theListsBackgroundsFollowTheirOwnKinds() {
        fun style(color: String) = SurfaceStyle(surface = ColorSpec(fixed = color))
        val config = StyleConfig(
            general = mapOf(
                SurfaceGroup.PANELS to style("#FF000001"), SurfaceGroup.WINDOWS to style("#FF000002"),
                SurfaceGroup.BARS to style("#FF000003")
            ),
            own = emptySet()
        )
        fun colors(config: StyleConfig) = listOf(SurfaceId.LIST_PANEL, SurfaceId.LIST_APPS, SurfaceId.LETTERS)
            .map { config.effective(it).surface.fixed }

        assertEquals(listOf("#FF000001", "#FF000002", "#FF000003"), colors(config))
        val own = config.withOwn(SurfaceId.LIST_APPS, true).with(SurfaceId.LIST_APPS, style("#FF000009"))
        assertEquals(listOf("#FF000001", "#FF000009", "#FF000003"), colors(own))
    }

    // Nebula: the drawer dock lies on the drawer, whose window blur shows
    // through it: it draws the wallpaper's picture itself only once it has
    // its own style, and starts that with none.
    @Test
    fun theDrawerDockBlursThePictureOnlyUnderItsOwnStyle() {
        val following = LauncherPrefs(drawer = DrawerPrefs(drawerBgBlur = 60))
        assertEquals(60, BackdropStrength.of(following, SurfaceId.DRAWER_DOCK))
        assertEquals(0, BackdropStrength.picture(following, SurfaceId.DRAWER_DOCK))

        val own = following.withColors {
            copy(styleConfig = StyleConfig.EMPTY.withOwn(SurfaceId.DRAWER_DOCK, true).encode())
        }
        assertEquals(0, BackdropStrength.picture(own, SurfaceId.DRAWER_DOCK))
        val set = BackdropStrength.with(own, SurfaceId.DRAWER_DOCK, 35)
        assertEquals(35, BackdropStrength.picture(set, SurfaceId.DRAWER_DOCK))
        assertEquals(60, BackdropStrength.of(set, SurfaceId.DRAWER))
    }
}
