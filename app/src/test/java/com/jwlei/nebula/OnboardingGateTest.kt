package com.jwlei.nebula

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.StoreKeys
import com.jwlei.nebula.data.writeRestored
import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingGateTest {
    @Test
    fun restoringSettingsCompletesSetupWithoutDependingOnLayoutItems() {
        val target = mutablePreferencesOf()
        LauncherPreferences.writeRestored(target, LauncherPrefs(home = HomePrefs(gridRows = 7)))
        assertEquals(7, LauncherPreferences.decode(target).home.gridRows)
        assertEquals(true, target[StoreKeys.onboardingDone])
        assertEquals(true, target[StoreKeys.homePromptShown])
    }
}
