package com.jwlei.nebula

import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Process
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.children
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.onboarding.HomePreviewView
import com.jwlei.nebula.ui.settings.preview.SettingsPreviewView
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: a Spacing page opened by a link is up before the layout and the apps
// are read. Its preview fills in as they come; it used to stay empty.
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 29)
class SpacingPreviewTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun theHomeScreensHasItsItems() {
        val model = runBlocking { context.appGraph.repository.modelFlow.first() }
        val onPage = model.items.count { it.container == ContainerType.WORKSPACE && it.page == model.defaultPage }
        assumeTrue("nothing on the main page", onPage > 0)
        open(R.string.settings_section_home)
        waitFor { shown().filterIsInstance<HomePreviewView>().any { it.childCount >= onPage } }
    }

    @Test
    fun theDrawersHasItsApps() {
        val names = context.getSystemService(LauncherApps::class.java)
            .getActivityList(null, Process.myUserHandle()).map { it.label.toString() }.toSet()
        open(R.string.settings_section_drawer)
        waitFor {
            val preview = shown().filterIsInstance<SettingsPreviewView>().firstOrNull { it.whole != null }
            preview != null && within(preview).filterIsInstance<TextView>().count { it.text.toString() in names } > 1
        }
    }

    private fun open(@StringRes section: Int) = context.startActivity(
        Intent(context, SettingsActivity::class.java)
            .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, section)
            .putExtra(SettingsActivity.EXTRA_HIGHLIGHT_TITLE_RES, R.string.home_room_sides)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    )

    private fun shown(): Sequence<View> = WindowInspector.getGlobalWindowViews().asSequence().flatMap(::within)

    private fun within(view: View): Sequence<View> =
        sequenceOf(view) + ((view as? ViewGroup)?.children?.flatMap(::within) ?: emptySequence())

    private fun waitFor(holds: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + WAIT_MS
        var held = false
        while (!held) {
            check(SystemClock.uptimeMillis() < deadline) { "the preview stayed empty" }
            instrumentation.runOnMainSync { held = holds() }
            SystemClock.sleep(POLL_MS)
        }
    }

    private companion object {
        const val WAIT_MS = 10_000L
        const val POLL_MS = 100L
    }
}
