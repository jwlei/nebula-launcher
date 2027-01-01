package com.jwlei.nebula

import android.content.Intent
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.textfield.TextInputLayout
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// A folder's or tab's own page says which it is, in its title and on its name
// field, also once it is turned into the other.
@RunWith(AndroidJUnit4::class)
class GroupTitleTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val store = context.appGraph.preferences
    private val group = DrawerGroup("Media", emptySet(), type = DrawerGroupType.FOLDER, id = DrawerGroup.newId())

    @Before
    fun addFolder() = runBlocking { store.updateDrawerGroups { it + group } }

    @After
    fun removeFolder() = runBlocking { store.updateDrawerGroups { all -> all.filterNot { it.id == group.id } } }

    @Test
    fun theTitleSaysFolderOrTab() {
        val page = Intent(context, SettingsActivity::class.java)
            .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, R.string.drawer_tabs_folders)
            .putExtra(SettingsActivity.EXTRA_DRAWER_GROUP, group.id)
        ActivityScenario.launch<SettingsActivity>(page).use { scenario ->
            waitFor(scenario, "${context.getString(R.string.folder)} · Media", R.string.folder_name)
            scenario.onActivity { it.findViewById<TextView>(R.id.groupChangeType).performClick() }
            waitFor(scenario, "${context.getString(R.string.group_type_tab)} · Media", R.string.tab_name)
        }
    }

    private fun waitFor(scenario: ActivityScenario<SettingsActivity>, title: String, label: Int) {
        val wanted = title to context.getString(label)
        var shown: Pair<String, String>? = null
        val end = System.currentTimeMillis() + WAIT_MS
        while (shown != wanted && System.currentTimeMillis() < end) {
            Thread.sleep(POLL_MS)
            scenario.onActivity {
                shown = it.findViewById<TextView>(R.id.settingsTitle).text.toString() to
                    it.findViewById<TextInputLayout>(R.id.groupNameLayout).hint.toString()
            }
        }
        assertEquals(wanted, shown)
    }

    private companion object {
        const val WAIT_MS = 10_000L
        const val POLL_MS = 100L
    }
}
