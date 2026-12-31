package com.jwlei.nebula.modes

import com.jwlei.nebula.data.GesturePrefs
import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withGestures
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StyleGesturesTest {

    private val search = GestureBinding(GestureAction.OPEN_SEARCH)
    private val lock = GestureBinding(GestureAction.LOCK_SCREEN)

    private fun prefs(mode: LauncherMode) = LauncherPrefs(
        gestures = GesturePrefs(
            gestureBindings = setOf("SWIPE_UP:OPEN_SETTINGS")
        ),
        home = HomePrefs(
            homeScreens = HomeScreens(experimental = true, mode = mode).encode()
        )
    )

    private fun swipeUp(prefs: LauncherPrefs) =
        GestureDefaults.decode(HomeScreens.onHome(prefs).gestures.gestureBindings).getValue(Gesture.SWIPE_UP).action

    private fun home(prefs: LauncherPrefs) =
        GestureDefaults.decodeBinding(HomeScreens.onHome(prefs).gestures.homeButtonAction).action

    @Test
    fun aStyleUsesTheGesturesPageUntilItHasItsOwn() {
        val shared = prefs(LauncherMode.LIST)
        assertEquals(GestureAction.OPEN_SETTINGS, swipeUp(shared))

        // Its own start as those, and each changes alone.
        val own = StyleGestures.withOwn(shared, LauncherMode.LIST, true)
        assertEquals(GestureAction.OPEN_SETTINGS, swipeUp(own))
        val changed = StyleGestures.with(own, LauncherMode.LIST, Gesture.SWIPE_UP, search)
        assertEquals(GestureAction.OPEN_SEARCH, swipeUp(changed))
        assertEquals(shared.gestures.gestureBindings, changed.gestures.gestureBindings)

        // Off and on again, what was set is still there.
        val off = StyleGestures.withOwn(changed, LauncherMode.LIST, false)
        assertEquals(GestureAction.OPEN_SETTINGS, swipeUp(off))
        assertEquals(GestureAction.OPEN_SEARCH, swipeUp(StyleGestures.withOwn(off, LauncherMode.LIST, true)))
    }

    @Test
    fun oneStylesGesturesAreNotAnothers() {
        val list = StyleGestures.withOwn(prefs(LauncherMode.LIST), LauncherMode.LIST, true)
            .let { StyleGestures.with(it, LauncherMode.LIST, Gesture.SWIPE_UP, search) }
        assertEquals(GestureAction.OPEN_SETTINGS, swipeUp(HomeScreens.withMode(list, LauncherMode.INDEX)))
        assertEquals(GestureAction.OPEN_SETTINGS, swipeUp(HomeScreens.withMode(list, LauncherMode.GRID)))
    }

    // The drawer is the list itself there, so Home would leave the favorites.
    @Test
    fun homeStaysOnTheFavoritesUntilItIsGivenSomething() {
        val list = prefs(LauncherMode.LIST).withGestures { copy(homeButtonOnMainPage = false) }
        assertEquals(GestureAction.NONE, home(list))
        assertTrue(HomeScreens.onHome(list).gestures.homeButtonOnMainPage)
        assertEquals(GestureAction.OPEN_DRAWER, home(prefs(LauncherMode.INDEX)))
        assertEquals(GestureAction.OPEN_DRAWER, home(prefs(LauncherMode.GRID)))

        val set = StyleGestures.withHome(list, LauncherMode.LIST, lock)
        assertEquals(GestureAction.LOCK_SCREEN, home(set))
        assertEquals(list.gestures.homeButtonAction, set.gestures.homeButtonAction)
    }

    @Test
    fun whereHomeRunsAndReturnsIsTheStylesOwn() {
        val list = prefs(LauncherMode.LIST)
            .let { StyleGestures.withHomeOnMain(it, LauncherMode.LIST, false) }
            .let { StyleGestures.withReturnHome(it, LauncherMode.LIST, false) }
        assertFalse(HomeScreens.onHome(list).gestures.homeButtonOnMainPage)
        assertFalse(HomeScreens.onHome(list).gestures.homeReturnToDefaultPage)

        val grid = HomeScreens.onHome(HomeScreens.withMode(list, LauncherMode.GRID))
        assertTrue(grid.gestures.homeButtonOnMainPage)
        assertTrue(grid.gestures.homeReturnToDefaultPage)
    }
}
