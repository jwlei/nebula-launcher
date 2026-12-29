package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PrivacyPrefs
import com.jwlei.nebula.data.withPrivacy
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

// What the menu of Search by index's app drawer button has a row for.
class IndexRevealTest {

    private val hidden = LauncherPrefs(privacy = PrivacyPrefs(hiddenApps = setOf("0/a/a")))
    private val both = hidden.withPrivacy { copy(lockedApps = setOf("0/b/b")) }

    private fun always(prefs: LauncherPrefs) =
        SurfaceSpacing.with(prefs, SurfaceId.INDEX) { it.copy(alwaysHidden = true) }

    @Test
    fun onlyWhatThereIsHasARow() {
        assertFalse(IndexReveal.offered(LauncherPrefs()).any)
        assertEquals(IndexReveal(hidden = true), IndexReveal.offered(hidden))
        assertEquals(IndexReveal(hidden = true, locked = true), IndexReveal.offered(both))
    }

    @Test
    fun hiddenAppsThatAlwaysShowHaveNoneAndPrivateOnesKeepTheirs() {
        assertFalse(IndexReveal.offered(always(hidden)).any)
        assertEquals(IndexReveal(locked = true), IndexReveal.offered(always(both)))
    }
}
