package com.jwlei.nebula

import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.nebulaStore
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.backdrop.Backdrop
import com.jwlei.nebula.ui.backdrop.BackdropDrawable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Blur turned on while the home screen is up shows at once: the background
// becomes one that can draw it, without Nebula being started again.
@RunWith(AndroidJUnit4::class)
class HomeBlurTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val preferences = context.appGraph.preferences
    private lateinit var storeBefore: Preferences

    @Before
    fun openWithoutBlur() {
        assumeTrue(Backdrop.supported())
        runBlocking {
            storeBefore = context.nebulaStore.data.first()
            preferences.set(Pref.dockEnabled, true)
            preferences.set(Pref.dockBgStyle, DockBgStyle.ROUNDED)
            preferences.set(Pref.dockBgBlur, 0)
            preferences.set(Pref.homeBgBlur, 0)
        }
        context.startActivity(
            Intent(context, LauncherActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        assertTrue(device.wait(Until.hasObject(By.res(context.packageName, "workspacePager")), WAIT_MS))
        device.waitForIdle()
    }

    @After
    fun putTheSettingsBack() {
        if (!::storeBefore.isInitialized) return
        runBlocking {
            context.nebulaStore.edit { store ->
                store.clear()
                store += storeBefore
            }
        }
    }

    @Test
    fun theDockBlursAsSoonAsItIsTurnedOn() {
        assertTrue("the dock has no background", eventually { dock() != null })
        assertFalse(dock() is BackdropDrawable)

        runBlocking { preferences.set(Pref.dockBgBlur, BLUR) }

        assertTrue("the dock can't draw its blur", eventually { dock() is BackdropDrawable })
    }

    @Test
    fun theHomeScreenBlursAsSoonAsItIsTurnedOn() {
        assertFalse(home() is BackdropDrawable)

        runBlocking { preferences.set(Pref.homeBgBlur, BLUR) }

        assertTrue("the home screen can't draw its blur", eventually { home() is BackdropDrawable })
    }

    private fun dock(): Drawable? = background { it.findViewById(R.id.dockBar) }

    private fun home(): Drawable? = background { it.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) }

    private fun background(view: (LauncherActivity) -> View): Drawable? {
        var found: Drawable? = null
        instrumentation.runOnMainSync {
            found = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<LauncherActivity>().singleOrNull()?.let(view)?.background
        }
        return found
    }

    private fun eventually(holds: () -> Boolean): Boolean {
        val end = SystemClock.uptimeMillis() + WAIT_MS
        while (SystemClock.uptimeMillis() < end) {
            if (holds()) return true
            SystemClock.sleep(POLL_MS)
        }
        return holds()
    }

    private companion object {
        const val BLUR = 200
        const val WAIT_MS = 10_000L
        const val POLL_MS = 100L
    }
}
