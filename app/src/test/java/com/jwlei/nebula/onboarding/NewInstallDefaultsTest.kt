package com.jwlei.nebula.onboarding

import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.HomeButtonAction
import com.jwlei.nebula.ui.DrawerIndexButton
import com.jwlei.nebula.ui.DrawerSearchRow
import com.jwlei.nebula.ui.IndexInBar
import com.jwlei.nebula.ui.backdrop.CaptureMethod
import com.jwlei.nebula.ui.settings.RowReset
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
        assertEquals(GestureAction.DEFAULT_PAGE, HomeButtonAction.effective(started.gestures.homeButtonAction).action)
        assertTrue(started.gestures.homeButtonOnMainPage)
    }

    @Test
    fun theDrawerOpensWithoutTheKeyboard() {
        assertFalse(started.drawer.drawerAutoKeyboard)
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
        assertEquals(GestureAction.OPEN_DRAWER, HomeButtonAction.effective(fresh.gestures.homeButtonAction).action)
        assertTrue(fresh.drawer.drawerAutoKeyboard)
        assertFalse(DrawerSearchRow.hasIndex(fresh))
        assertEquals(com.jwlei.nebula.ui.FolderScroll.HORIZONTAL, fresh.folders.folderScroll)
    }

    // Whether or not the accessibility service is on for gestures.
    @Test
    fun blursPictureIsTakenByTheScreenCapture() {
        assertEquals(CaptureMethod.SCREEN, DrawerExtras.of(started).captureMethod)
        assertEquals(CaptureMethod.UNPICKED, DrawerExtras.of(fresh).captureMethod)
    }

    @Test
    fun resetToDefaultGivesThemToo() {
        val defaults = RowReset.fresh(DeviceProfile.PHONE)
        assertEquals(NewInstallDefaults.homeAction, defaults.gestures.homeButtonAction)
        assertFalse(defaults.drawer.drawerAutoKeyboard)
        assertTrue(IndexInBar.inside(defaults))
        assertEquals(com.jwlei.nebula.ui.FolderScroll.VERTICAL, defaults.folders.folderScroll)
    }
}
