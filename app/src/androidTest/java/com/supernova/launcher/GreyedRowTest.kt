package com.supernova.launcher

import android.content.Intent
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.Pref
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: a tap on a greyed row opens the page of the setting it needs, on
// that setting, and Back returns.
@RunWith(AndroidJUnit4::class)
class GreyedRowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val preferences = LauncherPreferences(context)
    private var badges = false

    @Before
    fun turnBadgesOff() = runBlocking {
        badges = preferences.snapshot().badges
        preferences.set(Pref.badges, false)
    }

    @After
    fun putBadgesBack() = runBlocking { preferences.set(Pref.badges, badges) }

    @Test
    fun aTapLeadsToTheSettingNeededAndBackReturns() {
        val open = Intent(context, SettingsActivity::class.java)
            .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, R.string.settings_section_folders)
            .putExtra(SettingsActivity.EXTRA_HIGHLIGHT_TITLE_RES, R.string.folder_badges)
        ActivityScenario.launch<SettingsActivity>(open).use { scenario ->
            assertNotNull(row(R.string.folder_badges))
            scenario.onActivity { it.tap(R.string.folder_badges) }

            assertNotNull(row(R.string.badges))
            scenario.onActivity { it.assertPage(R.string.settings_section_icons) }

            device.pressBack()
            assertNotNull(row(R.string.folder_badges))
            scenario.onActivity { it.assertPage(R.string.settings_section_folders) }
        }
    }

    private fun row(title: Int) = device.wait(Until.findObject(By.text(context.getString(title))), TIMEOUT_MS)

    private fun SettingsActivity.tap(title: Int) {
        val list = findViewById<RecyclerView>(R.id.settingsRecycler)
        val named = ArrayList<View>()
        list.findViewsWithText(named, getString(title), View.FIND_VIEWS_WITH_TEXT)
        requireNotNull(list.findContainingItemView(named.first())).performClick()
    }

    private fun SettingsActivity.assertPage(title: Int) =
        assertEquals(getString(title), findViewById<TextView>(R.id.settingsTitle).text.toString())

    private companion object {
        const val TIMEOUT_MS = 5000L
    }
}
