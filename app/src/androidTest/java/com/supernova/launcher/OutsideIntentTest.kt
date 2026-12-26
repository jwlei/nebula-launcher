package com.supernova.launcher

import android.app.Activity
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Point
import android.os.BadParcelableException
import android.os.Bundle
import android.os.Parcel
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.supernova.launcher.gesture.ExternalActions
import com.supernova.launcher.gesture.GestureAction
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: intents as any app can send them, with an extra of a class that
// isn't on the phone. The home screen stays up and does what the rest of the
// intent asks. The tests run in the launcher's own process, so a crash there
// ends the run ("Process crashed") rather than failing one of them.
//
// Where the crash was: on Android 9 to 12 all of these, on Android 13 and
// later only aPinRequestOfAnUnknownClassIsTurnedAway (OutsideIntent has why).
//
// They change no layout and no setting. Run them as SmokeTest's header says.
@RunWith(AndroidJUnit4::class)
class OutsideIntentTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val appId = context.packageName

    @Before
    fun showHome() {
        context.startActivity(
            Intent(context, LauncherActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        assertTrue("the home screen didn't draw", shows("workspacePager"))
        device.waitForIdle()
        closeDrawer()
        assertFalse("the drawer didn't close", drawerShows())
    }

    @After
    fun closeDrawer() {
        // Android gives the first Back to the open keyboard: a short wait for
        // that one. A slow phone's keyboard can take the next one too, so
        // there is a third.
        for (wait in listOf(KEYBOARD_WAIT_MS, WAIT_MS, WAIT_MS)) {
            if (!drawerShows()) return
            device.pressBack()
            device.wait(Until.gone(By.res(appId, "drawerSheet")), wait)
        }
    }

    @Test
    fun theRunningHomeScreenTakesAnActionWithAnUnknownExtraAndQuery() =
        opensTheDrawer(LauncherActivity::class.java, FOREIGN, ExternalActions.EXTRA_QUERY)

    @Test
    fun theHomeScreenStartsWithAnUnknownExtra() {
        instrumentation.runOnMainSync {
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<LauncherActivity>().forEach { it.finish() }
        }
        opensTheDrawer(LauncherActivity::class.java, FOREIGN)
    }

    @Test
    fun theTrampolineHandsOnAnActionWithAnUnknownExtraAndQuery() =
        opensTheDrawer(ActionTrampolineActivity::class.java, FOREIGN, ExternalActions.EXTRA_QUERY)

    @Test
    fun theOtherOpenScreensCloseOnAnUnknownExtra() {
        closesByItself(ApplyIconPackActivity::class.java, FOREIGN)
        closesByItself(ActionShortcutActivity::class.java, FOREIGN)
        closesByItself(PinRequestActivity::class.java, FOREIGN)
    }

    @Test
    fun aPinRequestOfAnUnknownClassIsTurnedAway() =
        closesByItself(PinRequestActivity::class.java, LauncherApps.EXTRA_PIN_ITEM_REQUEST)

    private fun opensTheDrawer(target: Class<out Activity>, vararg keys: String) {
        context.startActivity(
            Intent(context, target)
                .setAction(ExternalActions.intentAction(GestureAction.OPEN_DRAWER))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .replaceExtras(unreadable(*keys))
        )
        assertTrue("the drawer didn't open", shows("drawerSheet"))
        device.waitForIdle()
    }

    // With nothing in the intent it can use, the screen finishes as it is
    // created. The monitor answers once onCreate is through.
    private fun closesByItself(screen: Class<out Activity>, key: String) {
        val monitor = instrumentation.addMonitor(screen.name, null, false)
        try {
            context.startActivity(
                Intent(context, screen).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).replaceExtras(unreadable(key))
            )
            val opened = monitor.waitForActivityWithTimeout(WAIT_MS)
            checkNotNull(opened) { "${screen.simpleName} didn't start" }
            assertTrue("${screen.simpleName} stayed open", opened.isFinishing)
            device.waitForIdle()
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }

    // Extras still packed as they came from another app, those under [keys]
    // objects of a class that exists nowhere: a Point, its class renamed in
    // the packed bytes to one as long. Bytes go through ISO_8859_1, which
    // keeps each as one character.
    private fun unreadable(vararg keys: String): Bundle {
        val readable = Bundle().apply { keys.forEach { putParcelable(it, Point(1, 2)) } }
        val bytes = parcel { it.writeBundle(readable) }.use { it.marshall() }
        fun packed(name: String) = String(name.toByteArray(Charsets.UTF_16LE), Charsets.ISO_8859_1)
        val renamed = String(bytes, Charsets.ISO_8859_1)
            .replace(packed(Point::class.java.name), packed(MISSING_CLASS))
            .toByteArray(Charsets.ISO_8859_1)
        val extras = parcel {
            it.unmarshall(renamed, 0, renamed.size)
            it.setDataPosition(0)
        }.use { checkNotNull(it.readBundle(context.classLoader)) }
        // On a copy, so the extras sent stay packed. By get, which reads the
        // object on every Android version.
        @Suppress("DEPRECATION")
        keys.forEach { key ->
            assertThrows("$key can be read", BadParcelableException::class.java) { Bundle(extras).get(key) }
        }
        return extras
    }

    private fun parcel(fill: (Parcel) -> Unit): Parcel = Parcel.obtain().also(fill)

    private fun <T> Parcel.use(read: (Parcel) -> T): T = try {
        read(this)
    } finally {
        recycle()
    }

    private fun drawerShows(): Boolean = device.hasObject(By.res(appId, "drawerSheet"))

    private fun shows(viewId: String): Boolean =
        device.wait(Until.hasObject(By.res(appId, viewId)), WAIT_MS)

    private companion object {
        const val WAIT_MS = 5_000L
        const val KEYBOARD_WAIT_MS = 500L

        // A key Nebula never reads.
        const val FOREIGN = "com.example.extra.THING"

        // As long as android.graphics.Point.
        const val MISSING_CLASS = "nowhere.graphics.Point"
    }
}
