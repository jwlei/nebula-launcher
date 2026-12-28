package com.supernova.launcher

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.StoreKeys
import com.supernova.launcher.data.writeRestored
import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingGateTest {
    @Test
    fun restoringSettingsCompletesSetupWithoutDependingOnLayoutItems() {
        val target = mutablePreferencesOf()
        LauncherPreferences.writeRestored(target, LauncherPrefs(gridRows = 7))
        assertEquals(7, LauncherPreferences.decode(target).gridRows)
        assertEquals(true, target[StoreKeys.onboardingDone])
        assertEquals(true, target[StoreKeys.homePromptShown])
    }
}
