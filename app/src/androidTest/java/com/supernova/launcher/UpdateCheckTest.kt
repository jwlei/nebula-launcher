package com.supernova.launcher

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.widget.EditText
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.ui.settings.RowSpot
import com.supernova.launcher.ui.settings.SettingsAdapter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: Check for updates on Settings' main list (UpdateCheck). No browser
// opens: the test takes the link in its place.
@RunWith(AndroidJUnit4::class)
class UpdateCheckTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val browser = Browser()

    @Before
    fun standInForTheBrowser() = instrumentation.addMonitor(browser)

    @After
    fun letLinksThrough() = instrumentation.removeMonitor(browser)

    @Test
    fun theRowOpensTheLatestReleaseOnGitHub() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { it.rows().scrollToPosition(it.updateRow()) }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                val row = activity.rows().findViewHolderForAdapterPosition(activity.updateRow())
                requireNotNull(row).itemView.performClick()
            }
            assertEquals(listOf("https://github.com/jwlei/nebula-launcher/releases/latest"), browser.opened)
        }
    }

    @Test
    fun searchFindsItByItsNameAndByWhatPeopleCallIt() {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            for (query in listOf("update", "new version", "obtainium")) {
                scenario.onActivity { activity ->
                    activity.findViewById<EditText>(R.id.rootSearchInput).setText(query)
                    assertTrue("\"$query\" doesn't find it", activity.updateRow() >= 0)
                }
            }
        }
    }

    private fun SettingsActivity.rows(): RecyclerView = findViewById(R.id.settingsRecycler)

    private fun SettingsActivity.updateRow(): Int =
        (rows().adapter as SettingsAdapter).positionOf(RowSpot(R.string.check_updates))

    // Takes every link the app opens, and keeps its address.
    private class Browser : Instrumentation.ActivityMonitor() {
        val opened = mutableListOf<String>()

        override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
            if (intent.action != Intent.ACTION_VIEW) return null
            opened += intent.dataString.orEmpty()
            return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
        }
    }
}
