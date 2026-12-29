package com.jwlei.nebula

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.search.CustomSearchChip
import com.jwlei.nebula.ui.SearchBarConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomChipUiTest {
    @Test
    fun savedProviderReopensWithItsNameAndUrl() = runBlocking<Unit> {
        assumeTrue(InstrumentationRegistry.getArguments().getString("nebulaDisposable") == "true")
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val context = instrumentation.targetContext
        val store = context.appGraph.preferences
        val before = store.snapshot()
        val intent = Intent(context, SettingsActivity::class.java)
            .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, R.string.settings_section_search)
            .putExtra(SettingsActivity.EXTRA_HIGHLIGHT_TITLE_RES, R.string.search_with_sites)
        // Nebula: a sheet still growing for a new row takes a touch for itself, so the tap waits it out.
        fun tap(label: String) {
            device.waitForIdle()
            requireNotNull(device.wait(Until.findObject(By.text(label)), 5000L)) { label }.click()
        }
        fun tap(label: Int) = tap(context.getString(label))
        val field = By.clazz("android.widget.EditText")
        try {
            store.set(
                Pref.searchBarConfig,
                SearchBarConfig.decode(before.search.searchBarConfig).copy(providers = emptyList()).encode()
            )
            val chip = CustomSearchChip("Library", "https://example.org/search?q=%s")
            ActivityScenario.launch<SettingsActivity>(intent).use {
                tap(R.string.search_with_sites)
                tap(R.string.search_chip_add)
                device.wait(Until.hasObject(field), 5000L)
                val fields = device.findObjects(field).sortedBy { it.visibleBounds.top }
                fields[0].text = chip.name
                fields[1].text = chip.template
                tap(R.string.ok)
                tap(R.string.save)
                val saved = withTimeout(5000L) {
                    store.flow.map {
                        SearchBarConfig.decode(it.search.searchBarConfig).providers
                    }.first { it.isNotEmpty() }
                }
                assertEquals(listOf(chip), saved)
            }
            ActivityScenario.launch<SettingsActivity>(intent).use {
                tap(R.string.search_with_sites)
                val edit = By.desc(context.getString(R.string.search_chip_edit, chip.name))
                requireNotNull(device.wait(Until.findObject(edit), 5000L)).click()
                device.wait(Until.hasObject(field), 5000L)
                assertEquals(setOf(chip.name, chip.template), device.findObjects(field).map { it.text }.toSet())
                tap(R.string.ok)
                // Nebula: a tap on its row in the sheet unticks it, and Save keeps it there.
                tap(chip.name)
                tap(R.string.save)
                withTimeout(5000L) {
                    store.flow.map { SearchBarConfig.decode(it.search.searchBarConfig).providers }
                        .first { it == listOf(chip.copy(enabled = false)) }
                }
            }
        } finally {
            store.setAll(
                listOf(
                    PrefWrite(Pref.searchBarConfig, before.search.searchBarConfig),
                    PrefWrite(Pref.searchChips, before.search.searchChips)
                )
            )
        }
    }
}
