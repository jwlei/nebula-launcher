package com.jwlei.nebula

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jwlei.nebula.data.RenamedClasses
import com.jwlei.nebula.data.RenamedFiles
import com.jwlei.nebula.data.UsageKeys
import com.jwlei.nebula.data.usageRenamed
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// The stores of an install from before Nebula's code was renamed, as real files
// on a phone's file system: written under the old names, moved, opened with
// today's migrations, and opened once more. In a folder of its own, away from
// the app's. What Android itself drops (widgets, the home role) needs an update
// from an older APK, which no test here can do.
@RunWith(AndroidJUnit4::class)
class RenamedStoreTest {

    private val files = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "renamed-store-test")
    private val counts = stringSetPreferencesKey("launch_counts")
    private val layout = stringPreferencesKey("layout")
    private val old = "com.jwlei.nebula/com.supernova.launcher.SettingsLauncherAlias"
    private val new = "com.jwlei.nebula/com.jwlei.nebula.SettingsLauncherAlias"

    @After
    fun tidy() {
        files.deleteRecursively()
    }

    @Test
    fun anOldInstallsStoresOpenUnderTodaysNames() = runBlocking {
        files.deleteRecursively()
        opened("supernova_store", emptyList()) { store -> store.edit { it[layout] = "{\"key\":\"$old\"}" } }
        opened("supernova_usage", emptyList()) { store -> store.edit { it[counts] = setOf("0/$old=4") } }

        repeat(2) {
            RenamedFiles.move(files)
            opened(RenamedFiles.SETTINGS, listOf(RenamedClasses.Migration())) { store ->
                assertEquals("{\"key\":\"$new\"}", store.data.first()[layout])
            }
            opened(RenamedFiles.USAGE, listOf(usageRenamed { setOf("accessibility") })) { store ->
                val values = store.data.first()
                assertEquals(setOf("0/$new=4"), values[counts])
                assertTrue("The guide is due", values[UsageKeys.updatedAcrossRename] == true)
                assertEquals(setOf("accessibility"), values[UsageKeys.oldGrants])
            }
        }
        assertFalse(file("supernova_store").exists() || file("supernova_usage").exists())
    }

    private fun file(name: String) = File(files, "datastore/$name.preferences_pb")

    // One store at a time on a file: closed again before the next opens it.
    private suspend fun opened(
        name: String,
        migrations: List<DataMigration<Preferences>>,
        use: suspend (DataStore<Preferences>) -> Unit
    ) {
        val job = Job()
        val store = PreferenceDataStoreFactory.create(
            migrations = migrations, scope = CoroutineScope(Dispatchers.IO + job)
        ) { file(name) }
        use(store)
        job.cancelAndJoin()
    }
}
