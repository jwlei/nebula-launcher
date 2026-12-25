package com.supernova.launcher.ui

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula's own page effects in the lists the home screen's and the drawer's
// transition are picked from.
class ScrollEffectTest {

    private val own = listOf(ScrollEffect.WHEEL, ScrollEffect.COLUMNS, ScrollEffect.SWAP)

    @Test
    fun theyComeAfterEveryEffectThereWas() {
        assertEquals(own, ScrollEffect.entries.drop(ScrollEffect.THROW.ordinal + 1))
        assertEquals(own, DrawerPageEffect.entries.drop(DrawerPageEffect.THROW.ordinal + 1).map { it.own })
    }

    @Test
    fun theirNamesAreReadLeniently() {
        own.forEach { assertEquals(it, ScrollEffect.fromName(it.name.lowercase())) }
        assertEquals(ScrollEffect.NONE, ScrollEffect.fromName("FROM_THE_FUTURE"))
    }

    @Test
    fun theStoreAndABackupKeepThem() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        own.forEach { effect ->
            val prefs = LauncherPrefs(scrollEffect = effect, drawerPageEffect = DrawerPageEffect.of(effect))
            val written = mutablePreferencesOf().also { LauncherPreferences.writeAll(it, prefs) }
            assertEquals(effect.name, written[Pref.scrollEffect.key])
            val stored = LauncherPreferences.decode(written)
            assertEquals(effect to effect, stored.scrollEffect to stored.drawerPageEffect.own)
            val backup = json.encodeToString(LauncherPrefs.serializer(), prefs)
            val restored = json.decodeFromString(LauncherPrefs.serializer(), backup)
            assertEquals(effect to effect, restored.scrollEffect to restored.drawerPageEffect.own)
        }
    }
}
