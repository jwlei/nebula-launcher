package com.supernova.launcher.fixture

import android.content.ComponentName
import android.content.Intent
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.LauncherActivity
import org.junit.Assert.assertTrue
import org.junit.rules.ExternalResource

// Nebula: makes this build the default home app for a test, and gives the
// place back after it. Android asks the default home app alone to add a
// shortcut, so on a new emulator the system's own launcher would answer.
class HomeApp : ExternalResource() {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val launcher = ComponentName(context, LauncherActivity::class.java).flattenToString()
    private var previous: String? = null

    override fun before() {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        previous = context.packageManager.resolveActivity(home, 0)?.activityInfo?.let {
            ComponentName(it.packageName, it.name).flattenToString()
        }
        assertTrue("not the home app", makeHome(launcher).contains("Success"))
    }

    override fun after() {
        previous?.takeIf { it != launcher }?.let(::makeHome)
    }

    private fun makeHome(app: String): String = ParcelFileDescriptor.AutoCloseInputStream(
        instrumentation.uiAutomation.executeShellCommand("cmd package set-home-activity $app")
    ).bufferedReader().use { it.readText() }
}
