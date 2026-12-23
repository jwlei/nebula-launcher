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
    }

    @After
    fun closeDrawer() {
        // Android gives the first Back to the open keyboard.
        repeat(2) {
            if (!device.hasObject(By.res(appId, "drawerSheet"))) return
            device.pressBack()
            device.wait(Until.gone(By.res(appId, "drawerSheet")), WAIT_MS)
        }
    }

    @Test
    fun theRunningHomeScreenTakesAnActionWithAnUnknownExtra() = opensTheDrawer(LauncherActivity::class.java, FOREIGN)

    @Test
    fun theRunningHomeScreenTakesAnActionWithAnUnknownQuery() =
        opensTheDrawer(LauncherActivity::class.java, ExternalActions.EXTRA_QUERY)

    @Test
    fun theHomeScreenStartsWithAnUnknownExtra() {
        instrumentation.runOnMainSync {
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<LauncherActivity>().forEach { it.finish() }
        }
        opensTheDrawer(LauncherActivity::class.java, FOREIGN)
    }

    @Test
    fun theTrampolineHandsOnAnActionWithAnUnknownExtra() =
        opensTheDrawer(ActionTrampolineActivity::class.java, FOREIGN)

    @Test
    fun theTrampolineHandsOnAnActionWithAnUnknownQuery() =
        opensTheDrawer(ActionTrampolineActivity::class.java, ExternalActions.EXTRA_QUERY)

    @Test
    fun theOtherOpenScreensCloseOnAnUnknownExtra() {
        closesByItself(ApplyIconPackActivity::class.java, FOREIGN)
        closesByItself(ActionShortcutActivity::class.java, FOREIGN)
        closesByItself(PinRequestActivity::class.java, FOREIGN)
    }

    @Test
    fun aPinRequestOfAnUnknownClassIsTurnedAway() =
        closesByItself(PinRequestActivity::class.java, LauncherApps.EXTRA_PIN_ITEM_REQUEST)

    private fun opensTheDrawer(target: Class<out Activity>, key: String) {
        context.startActivity(
            Intent(context, target)
                .setAction(ExternalActions.intentAction(GestureAction.OPEN_DRAWER))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .replaceExtras(unreadable(key))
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

    // Extras still packed as they came from another app, the one under [key]
    // an object of a class that exists nowhere: a Point, its class renamed in
    // the packed bytes to one as long. Bytes go through ISO_8859_1, which
    // keeps each as one character.
    private fun unreadable(key: String): Bundle {
        val readable = Bundle().apply { putParcelable(key, Point(1, 2)) }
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
        assertThrows("the extra can be read", BadParcelableException::class.java) { Bundle(extras).get(key) }
        return extras
    }

    private fun parcel(fill: (Parcel) -> Unit): Parcel = Parcel.obtain().also(fill)

    private fun <T> Parcel.use(read: (Parcel) -> T): T = try {
        read(this)
    } finally {
        recycle()
    }

    private fun shows(viewId: String): Boolean =
        device.wait(Until.hasObject(By.res(appId, viewId)), WAIT_MS)

    private companion object {
        const val WAIT_MS = 5_000L

        // A key Nebula never reads.
        const val FOREIGN = "com.example.extra.THING"

        // As long as android.graphics.Point.
        const val MISSING_CLASS = "nowhere.graphics.Point"
    }
}
