package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

// What a hold of Search by index's app drawer button shows.
class IndexRevealTest {

    private val nothing = IndexReveal()
    private val hidden = LauncherPrefs(hiddenApps = setOf("0/a/a"))
    private val both = hidden.copy(lockedApps = setOf("0/b/b"))

    private fun always(prefs: LauncherPrefs) =
        SurfaceSpacing.with(prefs, SurfaceId.INDEX) { it.copy(alwaysHidden = true) }

    @Test
    fun aHoldHasNothingToShowWithoutHiddenOrPrivateApps() {
        assertFalse(IndexReveal.holdable(LauncherPrefs()).any)
        assertFalse(nothing.afterHold(LauncherPrefs()).any)
    }

    @Test
    fun aHoldShowsWhatThereIsAndTheNextPutsItAway() {
        assertEquals(IndexReveal(hidden = true), nothing.afterHold(hidden))
        assertEquals(IndexReveal(hidden = true, locked = true), nothing.afterHold(both))
        assertEquals(nothing, IndexReveal(hidden = true, locked = true).afterHold(both))
    }

    // The lock was cancelled: the hidden ones show alone.
    @Test
    fun theNextHoldPutsTheHiddenAwayWhenThePrivateNeverCame() {
        assertEquals(nothing, IndexReveal(hidden = true).afterHold(both))
    }

    @Test
    fun withTheHiddenAlwaysThereAHoldIsForThePrivateOnly() {
        assertFalse(IndexReveal.holdable(always(hidden)).any)
        assertEquals(IndexReveal(locked = true), nothing.afterHold(always(both)))
        // Shown from the drawer's All tab, they don't use up the hold.
        assertEquals(IndexReveal(locked = true), IndexReveal(hidden = true).afterHold(always(both)))
    }

    @Test
    fun hiddenAppsAreNotAlwaysFoundUnlessAskedFor() {
        assertFalse(SurfaceSpacing.alwaysFindsHidden(hidden))
        assertEquals(true, SurfaceSpacing.alwaysFindsHidden(always(hidden)))
    }
}
