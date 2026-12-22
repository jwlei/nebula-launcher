package com.supernova.launcher

import android.content.Intent
import android.os.SystemClock
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.LockedAppsPicker
import com.supernova.launcher.ui.OpenDialogs
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: the Private apps list opens only past the phone's lock, so it must
// not still be there for whoever comes back to the screen it was left on.
// Opened here without the lock (LockedAppsPicker.show), as a test can't pass
// one. It only looks: nothing is ticked and no setting is written.
@RunWith(AndroidJUnit4::class)
class PrivateAppsListTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val list = By.res(context.packageName, "appTrayList")

    @Test
    fun leavingTheScreenClosesTheList() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            lateinit var settings: SettingsActivity
            lateinit var viewModel: LauncherViewModel
            scenario.onActivity {
                settings = it
                viewModel = ViewModelProvider(it, LauncherViewModel.Factory(it.appGraph))[LauncherViewModel::class.java]
            }
            // Once the apps are read: with none, no list opens.
            waitUntil("no apps to list") { viewModel.appsForPicking().isNotEmpty() }
            instrumentation.runOnMainSync { LockedAppsPicker.show(settings, viewModel) }
            assertTrue("the list did not open", device.wait(Until.hasObject(list), TIMEOUT_MS))

            device.pressHome()
            waitUntil("Settings was not left") { settings.lifecycle.currentState == Lifecycle.State.CREATED }
            // Its own intent, or the scenario loses track of it; not its
            // flags, which would start it afresh, with no list to find.
            context.startActivity(Intent(settings.intent).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            waitUntil("Settings did not come back") { settings.lifecycle.currentState == Lifecycle.State.RESUMED }

            // Asked of the app first: a window can be up a moment before the
            // device reports it. dismissAll says whether any dialog was open.
            var stillOpen = true
            instrumentation.runOnMainSync { stillOpen = OpenDialogs.dismissAll(settings) }
            assertFalse("the list was still open", stillOpen)
            assertFalse("the list still shows", device.hasObject(list))
        }
    }

    private fun waitUntil(failure: String, reached: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT_MS
        var done = false
        while (!done && SystemClock.uptimeMillis() < deadline) {
            instrumentation.runOnMainSync { done = reached() }
            if (!done) SystemClock.sleep(POLL_MS)
        }
        assertTrue(failure, done)
    }

    private companion object {
        // Android can take ten seconds to stop the screen that was left.
        const val TIMEOUT_MS = 15_000L
        const val POLL_MS = 100L
    }
}
