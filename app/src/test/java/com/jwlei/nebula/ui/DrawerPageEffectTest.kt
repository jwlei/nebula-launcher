package com.jwlei.nebula.ui

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
        assertEquals(
            DrawerPageEffect.SAME_AS_HOME, LauncherPreferences.decode(emptyPreferences()).drawer.drawerPageEffect
        )
        assertEquals(ScrollEffect.CUBE, drawerEffect(LauncherPrefs(home = HomePrefs(scrollEffect = ScrollEffect.CUBE))))
    }

    @Test
    fun anyPickSetsTheDrawerApartNoneToo() {
        fun picked(effect: DrawerPageEffect) =
            LauncherPrefs(
                home = HomePrefs(scrollEffect = ScrollEffect.CUBE), drawer = DrawerPrefs(drawerPageEffect = effect)
            )
        assertEquals(ScrollEffect.NONE, drawerEffect(picked(DrawerPageEffect.NONE)))
        assertEquals(ScrollEffect.DEPTH, drawerEffect(picked(DrawerPageEffect.DEPTH)))
    }

    @Test
    fun aDrawerEffectStoredBeforeKeeps() {
        ScrollEffect.entries.forEach { effect ->
            val read = LauncherPreferences.decode(mutablePreferencesOf(Pref.drawerPageEffect.key to effect.name))
            assertEquals(effect, read.drawer.drawerPageEffect.own, effect.name)
        }
        val unknown = LauncherPreferences.decode(mutablePreferencesOf(Pref.drawerPageEffect.key to "FROM_THE_FUTURE"))
        assertEquals(DrawerPageEffect.SAME_AS_HOME, unknown.drawer.drawerPageEffect)
    }
}
