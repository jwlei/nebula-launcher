package com.supernova.launcher.data

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.supernova.launcher.search.CustomSearchChip
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.DrawerTabOrder
import com.supernova.launcher.ui.FolderBehindEffect
import com.supernova.launcher.ui.FolderBehindParts
import com.supernova.launcher.ui.FolderOver
import com.supernova.launcher.ui.LabelConfig
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelOverride
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.settings.FolderOpenRows
import com.supernova.launcher.ui.settings.OverrideStart
import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.PresetPick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: two changes made before either is on screen, so both worked out
// from the same prefs, to settings that share one stored text: the one that
// lands second must leave the first's in (LauncherPreferences.setAll).
class PartWriteTest {

    private val shown = LauncherPrefs()

    // The store after something else changed that shown doesn't have yet.
    private fun storeChanged(): MutablePreferences = mutablePreferencesOf().also { store ->
        LauncherPreferences.writeAll(store, shown)
        LauncherPreferences.editDrawerExtras(store) {
            it.copy(menuArrow = false, dock = it.dock.withAdded(null, "app:0/a/a"))
        }
        LauncherPreferences.editLabelConfig(store) { it.with(LabelContext.DOCK, LabelOverride(size = 9)) }
    }

    @Test
    fun aWriteFromTheOldPrefsLeavesTheChangeSince() {
        listOf(
            "a tab's sort" to
                DrawerTabOrder.sortWrites(shown, "tab", DrawerSort.CUSTOM) { withOrder("tab", listOf("a")) },
            "behind folders" to FolderBehindParts.writes(FolderBehindEffect.BLUR.set(shown, FolderOver.DRAWER, 30)),
            "a folder's way of opening" to FolderOpenRows.opensWrites(shown, FolderOpen.STATIC),
            "a preset" to PresetPick.writes(shown, ColorPreset.BLACK_GRAPHITE),
            "Custom labels on" to OverrideStart.labels(shown, LabelContext.DRAWER).writes
        ).forEach { (what, writes) ->
            val store = storeChanged()
            val before = LauncherPreferences.decode(store)

            writes.forEach { it.into(store) }

            val after = LauncherPreferences.decode(store)
            assertTrue("$what changed nothing", after != before)
            assertEquals(what, false, DrawerExtras.of(after).menuArrow)
            assertEquals(what, listOf("app:0/a/a"), DrawerExtras.of(after).dock.entriesFor(null))
            assertEquals(what, 9, LabelConfig.decode(after.labelConfig).stored(LabelContext.DOCK).size)
        }
    }

    // The user's own search providers, saved just before another row of the
    // search bars' setup is changed.
    @Test
    fun aSearchRowsWriteFromTheOldPrefsLeavesTheProvidersSavedSince() {
        val books = CustomSearchChip("Books", "https://example.org/?q=%s")
        val store = mutablePreferencesOf().also { LauncherPreferences.writeAll(it, shown) }
        listOf(
            PartWrite.searchBars(shown) { copy(providers = listOf(books)) },
            PartWrite.searchBars(shown) { copy(finds = finds.copy(topCard = false)) }
        ).forEach { it.into(store) }

        val bars = SearchBarConfig.decode(LauncherPreferences.decode(store).searchBarConfig)
        assertEquals(listOf(books), bars.providers)
        assertEquals(false, bars.finds.topCard)
    }

    @Test
    fun itsValueIsWhatItComesToOverThePrefsItWasMadeFrom() {
        val write = PartWrite.extras(shown) { copy(locked = true) }
        assertEquals(DrawerExtras(locked = true), DrawerExtras.decode(write.value))
        assertEquals(write.value, LauncherPreferences.applied(shown, listOf(write)).drawerExtras)
    }
}
