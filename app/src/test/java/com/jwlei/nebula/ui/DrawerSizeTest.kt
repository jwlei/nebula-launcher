package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.settings.DrawerDockSpacing
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals

// The drawer dock's Width and Height, and the room round the drawer's apps.
class DrawerSizeTest {

    private fun prefs(padding: Int = 0, background: Boolean = true) = LauncherPrefs(
        drawer = DrawerPrefs(
            drawerPaddingH = padding,
            drawerExtras = DrawerExtras(dock = DrawerDock(enabled = true, background = background)).encode()
        )
    )

    // The width as seen, the drawer's own side padding in it.
    @Test
    fun theFullWidthIsPastTheDrawersPadding() {
        val inset = prefs(padding = 20)
        val full = DrawerDockWidth.with(inset, 0)

        assertEquals(0, DrawerDockWidth.side(full))
        assertEquals(-20, margin(full) - inward(full))
    }

    private fun margin(prefs: LauncherPrefs) =
        DrawerDockWidth.margin(prefs, DrawerDockWidth.of(prefs, columns = 5, screenDp = 400))

    private fun inward(prefs: LauncherPrefs) = DrawerDockSpacing.room(prefs).paddingSide

    @Test
    fun theWidthItHasStaysAsItIs() {
        for (before in listOf(prefs(), prefs(padding = 20), prefs(background = false))) {
            assertEquals(before, DrawerDockWidth.with(before, DrawerDockWidth.side(before)))
            assertEquals(
                DrawerDockSpacing.room(before).marginSide, margin(before)
            )
        }
    }

    @Test
    fun aMarginFromAWiderScreenStopsOnThisOne() {
        val wide = DrawerDockWidth.with(prefs(), 400)
        val most = maxOf(DrawerDockWidth.of(wide, columns = 5, screenDp = 400).mostSide, 112)
        assertEquals(most, margin(wide))
    }

    // The old sliders each at their most: 48 of the drawer's, 32 and 32 of
    // the dock's, on a small phone.
    @Test
    fun theMostTheOldMarginsGaveIsDrawnAsItWas() {
        val dock = DrawerDock(enabled = true, background = true, marginHDp = 32, paddingSideDp = -32)
        val old = LauncherPrefs(
            drawer = DrawerPrefs(drawerPaddingH = 48, drawerExtras = DrawerExtras(dock = dock).encode())
        )
        val width = DrawerDockWidth.of(old, columns = 5, screenDp = 360)

        assertEquals(112, DrawerDockWidth.side(old))
        assertEquals(32, DrawerDockWidth.margin(old, width))
        // And its Width reads what is drawn.
        assertEquals(112, width.drawn(DrawerDockWidth.side(old)))
    }

    @Test
    fun heightAddsTheSameOverAndUnder() {
        val apart = SurfaceSpacing.with(prefs(), SurfaceId.DRAWER_DOCK) { it.copy(paddingTop = 2, paddingBottom = 9) }
        val room = DrawerDockHeight.room(apart)
        val taller = DrawerDockHeight.with(apart, room + 5)

        assertEquals(2, room)
        assertEquals(DrawerDockHeight.both(apart) + 10, DrawerDockHeight.both(taller))
        assertEquals(apart, DrawerDockHeight.with(taller, room))
        assertEquals(listOf(32, 25), DrawerDockSpacing.room(DrawerDockHeight.with(apart, 99)).let {
            listOf(it.paddingBottom, it.paddingTop)
        })
    }

    @Test
    fun heightAsItWasIsUnsetAgain() {
        val before = prefs()
        val taller = DrawerDockHeight.with(before, DrawerDockHeight.room(before) + 5)
        assertEquals(before, DrawerDockHeight.with(taller, DrawerDockHeight.room(before)))
    }

    // Under the apps: as over them until set, and then neither moves the other.
    @Test
    fun theRoomUnderTheAppsFollowsTheOneOverThemUntilSet() {
        val before = LauncherPrefs(drawer = DrawerPrefs(drawerPaddingV = 12))
        assertEquals(12, DrawerAppsRoom.bottom(before))

        val low = DrawerAppsRoom.withBottom(before, 30)
        assertEquals(listOf(12, 30), listOf(low.drawer.drawerPaddingV, DrawerAppsRoom.bottom(low)))
        val top = DrawerAppsRoom.withTop(before, 4)
        assertEquals(listOf(4, 12), listOf(top.drawer.drawerPaddingV, DrawerAppsRoom.bottom(top)))
        assertEquals(DrawerAppsRoom.reset.own(before), DrawerAppsRoom.reset.own(top))
        assertEquals(before, DrawerAppsRoom.withTop(top, 12))
        assertEquals(DrawerAppsRoom.UNSET, DrawerAppsRoom.withBottom(low, 12).drawer.drawerPaddingBottom)
    }
}
