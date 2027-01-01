package com.jwlei.nebula.ui

import android.view.MotionEvent
import com.jwlei.nebula.data.GesturePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withFeed
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedRightSwipeTest {
    private val swipe = FeedRightSwipe(touchSlop = 10)

    private fun down(allowed: Boolean = true) =
        assertFalse(swipe.onTouch(MotionEvent.ACTION_DOWN, 0f, 0f, allowed))

    private fun move(x: Float, y: Float, allowed: Boolean = true) =
        assertFalse(swipe.onTouch(MotionEvent.ACTION_MOVE, x, y, allowed))

    private fun lift(x: Float = 100f, y: Float = 0f) =
        swipe.onTouch(MotionEvent.ACTION_UP, x, y, allowed = true)

    @Test
    fun openingPullNeedsAFreshPressBeforeTheActionCanFire() {
        down(allowed = false)
        move(80f, 0f)
        assertFalse(lift())
        down()
        move(60f, 8f)
        assertTrue(lift())
        assertFalse(lift())
    }

    @Test
    fun verticalScrollClosingDragAndHeldCardKeepTheLiftEvenAfterTurningRight() {
        down()
        move(4f, 18f)
        assertFalse(lift())
        down()
        move(-30f, 3f)
        assertFalse(lift())
        down()
        move(60f, 0f, allowed = false)
        assertFalse(lift())
    }

    @Test
    fun shortDiagonalAndLeftwardSwipesDoNothing() {
        down()
        assertFalse(lift(29f))
        down()
        assertFalse(lift(60f, -30f))
        down()
        assertFalse(lift(-80f))
        down()
        assertTrue(lift(30f))
    }

    @Test
    fun cancellationOrASecondPointerDisarmsTheSwipe() {
        for (action in listOf(MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN)) {
            down()
            move(50f, 0f)
            assertFalse(swipe.onTouch(action, 60f, 0f, allowed = true))
            assertFalse(lift())
        }
    }

    // Left open, the feed would lie over what they open.
    @Test
    fun theFeedClosesForWhatOpensOnTheHomeScreen() {
        assertTrue(GestureAction.LONG_PRESS in FeedRightSwipe.ON_HOME)
        assertTrue(GestureAction.OPEN_CHOSEN_FOLDER in FeedRightSwipe.ON_HOME)
        assertFalse(GestureAction.LAUNCH_APP in FeedRightSwipe.ON_HOME)
    }

    @Test
    fun usesTheRightSwipeTargetOnlyWhenEnabledAndMeaningful() {
        val target = GestureBinding(GestureAction.LAUNCH_APP, "pkg/cls@0", "App")
        val prefs = LauncherPrefs(
            gestures = GesturePrefs(gestureBindings = setOf(GestureDefaults.encode(Gesture.SWIPE_RIGHT, target)))
        )
        assertEquals(target, FeedRightSwipe.binding(prefs))
        assertNull(FeedRightSwipe.binding(prefs.withHome { copy(infiniteScroll = true) }))
        // Nebula: one page alone doesn't loop, and a feed on the right goes by the swipe left.
        assertEquals(target, FeedRightSwipe.binding(prefs.withHome { copy(infiniteScroll = true) }, pages = 1))
        assertNull(FeedRightSwipe.binding(prefs, rtl = true))
        assertNull(FeedRightSwipe.binding(prefs.withFeed { copy(feedEnabled = false) }))
        assertNull(FeedRightSwipe.binding(LauncherPrefs()))
        assertNull(
            FeedRightSwipe.binding(
                LauncherPrefs(gestures = GesturePrefs(gestureBindings = setOf("SWIPE_RIGHT:OPEN_FEED")))
            )
        )
    }
}
