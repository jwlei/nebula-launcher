package com.jwlei.nebula

import android.os.Build
import android.os.Bundle
import androidx.test.runner.AndroidJUnitRunner
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.ItemType
import kotlinx.coroutines.runBlocking

class LauncherTestRunner : AndroidJUnitRunner() {
    private var disposable = false

    override fun onCreate(arguments: Bundle) {
        disposable = arguments.getString("supernovaDisposable") == "true"
        super.onCreate(arguments)
    }

    override fun onStart() {
        if (disposable) {
            check(Build.HARDWARE in setOf("ranchu", "goldfish")) { "The launcher fixture requires an emulator" }
            val graph = targetContext.appGraph
            runBlocking {
                graph.preferences.markOnboardingComplete()
                graph.repository.seedDefaultLayout(listOf(
                    LauncherItem(
                        id = "fixture-settings",
                        itemType = ItemType.APP,
                        label = "Super Settings",
                        packageName = targetContext.packageName,
                        className = "com.jwlei.nebula.SettingsLauncherAlias"
                    )
                ))
            }
        }
        super.onStart()
    }
}
