package com.supernova.launcher.ui

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// The drawer's swipes play the home screen's effect until one is picked
// for the drawer, and a pick stored before (by its effect's name) keeps.
class DrawerPageEffectTest {

    @Test
    fun everyEffectCanBeTheDrawersOwn() {
        ScrollEffect.entries.forEach { assertEquals(it, DrawerPageEffect.of(it).own, it.name) }
        assertNull(DrawerPageEffect.SAME_AS_HOME.own)
        assertEquals(ScrollEffect.entries.size + 1, DrawerPageEffect.entries.size)
    }

    @Test
    fun untouchedTheDrawerFollowsTheHomeScreen() {
        assertEquals(DrawerPageEffect.SAME_AS_HOME, LauncherPreferences.decode(emptyPreferences()).drawerPageEffect)
        assertEquals(ScrollEffect.CUBE, drawerEffect(LauncherPrefs(scrollEffect = ScrollEffect.CUBE)))
    }

    @Test
    fun anyPickSetsTheDrawerApartNoneToo() {
        fun picked(effect: DrawerPageEffect) =
            LauncherPrefs(scrollEffect = ScrollEffect.CUBE, drawerPageEffect = effect)
        assertEquals(ScrollEffect.NONE, drawerEffect(picked(DrawerPageEffect.NONE)))
        assertEquals(ScrollEffect.DEPTH, drawerEffect(picked(DrawerPageEffect.DEPTH)))
    }

    @Test
    fun aDrawerEffectStoredBeforeKeeps() {
        ScrollEffect.entries.forEach { effect ->
            val read = LauncherPreferences.decode(mutablePreferencesOf(Pref.drawerPageEffect.key to effect.name))
            assertEquals(effect, read.drawerPageEffect.own, effect.name)
        }
        val unknown = LauncherPreferences.decode(mutablePreferencesOf(Pref.drawerPageEffect.key to "FROM_THE_FUTURE"))
        assertEquals(DrawerPageEffect.SAME_AS_HOME, unknown.drawerPageEffect)
    }

    @Test
    fun theStoreWritesItByName() {
        DrawerPageEffect.entries.forEach { effect ->
            val written = mutablePreferencesOf()
            LauncherPreferences.writeAll(written, LauncherPrefs(drawerPageEffect = effect))
            assertEquals(effect.name, written[Pref.drawerPageEffect.key])
            assertEquals(effect, LauncherPreferences.decode(written).drawerPageEffect)
        }
    }

    @Test
    fun aBackupRoundTripsAndAnOldOneKeepsItsPick() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        DrawerPageEffect.entries.forEach { effect ->
            val encoded = json.encodeToString(LauncherPrefs.serializer(), LauncherPrefs(drawerPageEffect = effect))
            assertTrue("\"drawerPageEffect\":\"${effect.name}\"" in encoded, encoded)
            assertEquals(effect, json.decodeFromString(LauncherPrefs.serializer(), encoded).drawerPageEffect)
        }
        val old = json.decodeFromString(LauncherPrefs.serializer(), """{"drawerPageEffect":"CUBE"}""")
        assertEquals(DrawerPageEffect.CUBE, old.drawerPageEffect)
    }
}
