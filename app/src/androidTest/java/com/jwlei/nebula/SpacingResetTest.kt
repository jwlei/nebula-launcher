package com.jwlei.nebula

import android.content.Intent
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: Hold to reset a setting works on the Spacing page, a list of its own
// over Settings, and its Undo shows over that page.
@RunWith(AndroidJUnit4::class)
class SpacingResetTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val preferences = context.appGraph.preferences
    private lateinit var before: LauncherPrefs

    @Before
    fun aDistanceThatIsSet() = runBlocking {
        before = preferences.snapshot()
        preferences.set(Pref.holdToReset, true)
        preferences.set(Pref.desktopPaddingH, SET_DP)
    }

    @After
    fun putTheSettingsBack() = runBlocking {
        preferences.set(Pref.holdToReset, before.app.holdToReset)
        preferences.set(Pref.desktopPaddingH, before.home.desktopPaddingH)
    }

    @Test
    fun aHoldOnADistancePutsItBackAndUndoShowsOverThePage() {
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, R.string.settings_section_home)
                .putExtra(SettingsActivity.EXTRA_HIGHLIGHT_TITLE_RES, R.string.home_room_sides)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        find(By.res(context.packageName, "screenStage"))
        find(By.text(context.getString(R.string.home_room_sides)))
        device.waitForIdle()
        find(By.text(context.getString(R.string.home_room_sides))).click(HOLD_MS)
        waitFor { sides() != SET_DP }
        find(By.text(context.getString(R.string.undo))).click()
        waitFor { sides() == SET_DP }
    }

    private fun sides() = runBlocking { preferences.snapshot() }.home.desktopPaddingH

    private fun find(what: BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(what), WAIT_MS)) { "no $what" }

    private fun waitFor(holds: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + WAIT_MS
        while (!holds()) {
            check(SystemClock.uptimeMillis() < deadline) { "it never came" }
            SystemClock.sleep(POLL_MS)
        }
    }

    private companion object {
        const val SET_DP = 37
        const val WAIT_MS = 10_000L
        const val POLL_MS = 50L

        // Past the hold, and short of the bar's time on the screen.
        const val HOLD_MS = 1_000L
    }
}
