package com.supernova.launcher

import android.os.SystemClock
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.ui.AppLock
import com.supernova.launcher.ui.FolderWidgetContents
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.widget.FolderWidgetSettings
import com.supernova.launcher.widget.FolderWidgetSettings.Kind
import com.supernova.launcher.widget.FolderWidgetSettings.Source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: an app made private leaves a Folder widget as it leaves the drawer,
// and is back in its place when it no longer is one. What it changes, it puts
// back.
@RunWith(AndroidJUnit4::class)
class FolderWidgetPrivateTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun aPrivateAppIsInNoFolderOfTheDrawersOrItsOwn() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            lateinit var viewModel: LauncherViewModel
            lateinit var contents: FolderWidgetContents
            scenario.onActivity {
                viewModel = ViewModelProvider(it, LauncherViewModel.Factory(it.appGraph))[LauncherViewModel::class.java]
                contents = FolderWidgetContents(it, viewModel)
            }
            waitUntil("no apps") { viewModel.visibleApps().size >= 2 }
            lateinit var keys: List<String>
            instrumentation.runOnMainSync { keys = viewModel.visibleApps().distinctBy { it.packageName }.take(2).map(viewModel::hiddenKey) }
            val group = DrawerGroup("Private test", keys.toSet(), type = DrawerGroupType.FOLDER, id = DrawerGroup.newId())
            val own = FolderWidgetSettings(source = Source(Kind.OWN, name = "Own", apps = keys))
            val drawer = FolderWidgetSettings(source = Source(Kind.DRAWER, id = group.id))
            fun shown(settings: FolderWidgetSettings) = contents.of(settings).items.map { "${it.userSerial}/${it.packageName}/${it.className}" }

            instrumentation.runOnMainSync { viewModel.addDrawerFolder(group, tab = null) }
            try {
                waitUntil("both apps show") { shown(drawer).toSet() == keys.toSet() }
                instrumentation.runOnMainSync { assertEquals(keys, shown(own)) }

                instrumentation.runOnMainSync { AppLock.setLocked(viewModel, setOf(keys[0]), locked = true) }
                waitUntil("the private app is out of both") { shown(own) == keys.drop(1) && shown(drawer) == keys.drop(1) }

                instrumentation.runOnMainSync { AppLock.setLocked(viewModel, setOf(keys[0]), locked = false) }
                waitUntil("it is back in its place") { shown(own) == keys && shown(drawer).toSet() == keys.toSet() }
            } finally {
                instrumentation.runOnMainSync {
                    AppLock.setLocked(viewModel, setOf(keys[0]), locked = false)
                    viewModel.removeGroup(group)
                }
                waitUntil("the folder is gone") { viewModel.drawerGroups().none { it.id == group.id } }
            }
        }
    }

    private fun waitUntil(what: String, reached: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT_MS
        var done = false
        while (!done && SystemClock.uptimeMillis() < deadline) {
            instrumentation.runOnMainSync { done = reached() }
            if (!done) SystemClock.sleep(POLL_MS)
        }
        assertTrue(what, done)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val POLL_MS = 100L
    }
}
