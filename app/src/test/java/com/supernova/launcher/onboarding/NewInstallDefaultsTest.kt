package com.supernova.launcher.onboarding

import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.HomeButtonAction
import com.supernova.launcher.ui.DrawerIndexButton
import com.supernova.launcher.ui.DrawerSearchRow
import com.supernova.launcher.ui.IndexInBar
import com.supernova.launcher.ui.settings.RowReset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Nebula: the defaults of 18 December reach a new install through the first
// run's start, and a phone set up before keeps what it had.
class NewInstallDefaultsTest {

    private val fresh = LauncherPrefs()
    private val started = LauncherPreferences.applied(
        fresh, OnboardingChoices.start(fresh, null, emptyMap(), DeviceProfile.PHONE)
    )

    @Test
    fun homeOnTheHomeScreenGoesToTheDefaultPageAndOpensNothing() {
        assertEquals(GestureAction.DEFAULT_PAGE, HomeButtonAction.effective(started.homeButtonAction).action)
        assertTrue(started.homeButtonOnMainPage)
    }

    @Test
    fun theDrawerOpensWithoutTheKeyboard() {
        assertFalse(started.drawerAutoKeyboard)
    }

    @Test
    fun theDrawerHasSearchByIndexInsideItsSearchBar() {
        assertTrue(DrawerSearchRow.hasField(started))
        assertTrue(DrawerSearchRow.hasIndex(started))
        assertTrue(IndexInBar.inside(started))
        assertEquals(DrawerIndexButton.OFF, IndexInBar.beside(started))
        assertEquals(DrawerIndexButton.OFF, DrawerSearchRow.besideTabs(started))
    }

    @Test
    fun aPhoneSetUpBeforeKeepsTheOldBehaviour() {
        assertEquals(GestureAction.OPEN_DRAWER, HomeButtonAction.effective(fresh.homeButtonAction).action)
        assertTrue(fresh.drawerAutoKeyboard)
        assertFalse(DrawerSearchRow.hasIndex(fresh))
    }

    @Test
    fun resetToDefaultGivesThemToo() {
        val defaults = RowReset.fresh(DeviceProfile.PHONE)
        assertEquals(NewInstallDefaults.homeAction, defaults.homeButtonAction)
        assertFalse(defaults.drawerAutoKeyboard)
        assertTrue(IndexInBar.inside(defaults))
    }
}
