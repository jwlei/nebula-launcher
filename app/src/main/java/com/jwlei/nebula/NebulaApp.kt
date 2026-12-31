package com.jwlei.nebula

import android.app.Application
import android.content.res.Resources
import android.os.LocaleList
import android.util.Log
import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.StoreKeys
import com.jwlei.nebula.data.nebulaStore
import com.jwlei.nebula.data.nebulaUsageStore
import com.jwlei.nebula.ui.theme.ThemeEngine
import com.jwlei.nebula.ui.theme.ThemeMode
import com.jwlei.nebula.widget.RenamedWidgets
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File

class NebulaApp : Application() {

    // The app's one set of services (AppGraph); every screen draws from it.
    val graph: AppGraph by lazy { AppGraph(this) }

    override fun onCreate() {
        super.onCreate()
        // Before anything opens one of them.
        com.jwlei.nebula.data.RenamedFiles.move(filesDir)
        installCrashHandler()
        Diagnostics.install(this)
        com.jwlei.nebula.data.StoreRecovery.install(this)
        com.jwlei.nebula.ui.OwnFont.install(this)
        applyStoredTheme()
        AppLanguage.install(this)
        com.jwlei.nebula.ui.PillToast.watch(this)
        com.jwlei.nebula.ui.NebulaLeft.watch(this)
        // Nebula: what its own widgets hear only while the app runs.
        com.jwlei.nebula.widget.own.OwnWidgets.start(this)
    }

    // Android 12 and older: the app's strings in the language picked in
    // Settings (AppLanguage), null while it follows the phone's.
    private var languageTags = ""
    private var languageResources: Resources? = null

    override fun getResources(): Resources = languageResources ?: super.getResources()

    // The phone's languages, best match for the app first, as Android sets
    // the process default from them (AppLanguage.keepPhoneDefault).
    val phoneLocales: LocaleList get() = super.getResources().configuration.locales

    // The language this process's own strings come in, as BCP 47 tags; ""
    // for the phone's. Android 13 and later do this themselves.
    fun useLanguage(tags: String) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU || tags == languageTags) return
        languageTags = tags
        languageResources = tags.takeIf { it.isNotEmpty() }?.let {
            // Follows the phone's other changes (dark theme, font size), as
            // any context made this way does.
            createConfigurationContext(AppLanguage.overrideFor(it)).resources
        }
    }

    // Night mode must be set before the first activity inflates anything, so
    // this one preference read is deliberately synchronous.
    private fun applyStoredTheme() {
        runLogged("apply stored theme") {
            val preferences = graph.preferences
            val prefs = runBlocking {
                // Before the first snapshot, so the launcher's first frame is
                // already on the grid this screen deserves.
                preferences.applyDeviceProfileOnce(DeviceProfile.forDevice(this@NebulaApp))
                // An unreadable store came back empty: the newest automatic
                // backup goes in before anything reads the settings.
                com.jwlei.nebula.data.StoreRecovery.recover(
                    this@NebulaApp, graph.repository, graph.catalog
                )
                finishRename()
                preferences.snapshot()
            }
            ThemeEngine.applyMode(this@NebulaApp, prefs)
        }
    }

    // Nebula: once, on an install from before its classes were renamed: what
    // Android kept by their old names. Before the home screen reads the layout.
    private suspend fun finishRename() {
        if (nebulaStore.data.first()[StoreKeys.renameToFinish] != true) return
        // Opened here for its migration, which notes what Android still lists
        // under the old names: those go when the phone restarts (OldGrants).
        runLogged("note the old grants") { nebulaUsageStore.data.first() }
        runLogged("point shortcuts at the renamed classes") { ActionShortcutActivity.repoint(this) }
        runLogged("put Nebula's own widgets back") { RenamedWidgets(this, graph.repository).putBack() }
    }

    private fun installCrashHandler() {
        val fallback = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                // Nebula: a crash that repeats (a widget's update, every half
                // hour) would otherwise fill the storage: the oldest half goes.
                trimCrashLog(crashLog(this@NebulaApp))
                crashLog(this@NebulaApp).appendText(
                    "\n$CRASH_ENTRY${java.time.Instant.now()} ===\n" +
                        "Version: ${versionLabel(this@NebulaApp)}\n" +
                        "Thread: ${thread.name}\n" +
                        Log.getStackTraceString(throwable) +
                        "\n"
                )
            }
            fallback?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        // Every entry opens with this marker, so a count of lines starting
        // with it is the number of crashes on record.
        const val CRASH_ENTRY = "=== "

        // Settings > About shares it: without a crash reporter, it is the
        // only way a tester's stack traces get back to the developer.
        fun crashLog(context: android.content.Context): File =
            File(context.filesDir, com.jwlei.nebula.data.RenamedFiles.CRASH_LOG)

        private const val CRASH_LOG_MAX_BYTES = 512 * 1024L

        // Past its size, the log keeps its newer half, from the first crash
        // in it (or, with none there, the first caught failure).
        internal fun trimmedCrashLog(text: String): String {
            val half = text.substring(text.length / 2)
            val entry = half.indexOf("\n$CRASH_ENTRY").takeIf { it >= 0 }
                ?: half.indexOf("\n${Diagnostics.CAUGHT_ENTRY}")
            return if (entry < 0) "" else half.substring(entry)
        }

        private fun trimCrashLog(log: File) {
            if (log.length() > CRASH_LOG_MAX_BYTES) log.writeText(trimmedCrashLog(log.readText()))
        }

        fun crashCount(context: android.content.Context): Int = runCatching {
            crashLog(context).takeIf { it.exists() }
                ?.useLines { lines -> lines.count { it.startsWith(CRASH_ENTRY) } }
        }.getOrNull() ?: 0

        // "0.1 (1)": versionName and versionCode, as About shows them.
        fun versionLabel(context: android.content.Context): String? = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "${info.versionName} (${androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(info)})"
        }.getOrNull()
    }
}
