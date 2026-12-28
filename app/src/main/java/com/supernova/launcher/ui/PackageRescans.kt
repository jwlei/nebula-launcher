package com.supernova.launcher.ui

import com.supernova.launcher.data.AppStamps

// Nebula: when a package reported as changed is worth reading the app list
// again (LauncherViewModel): only where it is another than the list knew, and
// once the screen is in sight again, for all that came meanwhile. A store
// updating its apps overnight had the whole list read for each of them, by
// every screen there was.
//
// home: the home screen's view model still reads the list out of sight for an
// app installed or removed, as its layout follows it. Settings' leaves it.
// stampOf: a package as it is now (AppStamps.of), asked off the main thread.
internal class PackageRescans(
    private val home: Boolean,
    private val stampOf: (userSerial: Long, packageName: String) -> String?
) {

    // What waited while out of sight. changed: known to be; reported: still to
    // be compared; all: the phone named none.
    data class Waited(
        val reported: Set<Pair<Long, String>> = emptySet(),
        val changed: Set<String> = emptySet(),
        val all: Boolean = false,
        val scan: Boolean = false
    )

    private val stamps = AppStamps()
    private var shown = true
    private var waited = Waited()

    // The screen came in sight or left it. Returns what is to be caught up on.
    @Synchronized
    fun shown(on: Boolean): Waited? {
        shown = on
        if (!on || waited == Waited()) return null
        return waited.also { waited = Waited() }
    }

    // The packages whose icons are to be drawn again, with a rescan, for a
    // report of these; empty for all of them, null for none.
    fun updated(userSerial: Long, packageNames: List<String>): List<String>? {
        val reported = packageNames.mapTo(LinkedHashSet()) { userSerial to it }
        if (waits { it.copy(reported = it.reported + reported, all = it.all || reported.isEmpty()) }) return null
        return redraws(Waited(reported, all = reported.isEmpty()))
    }

    fun redraws(waited: Waited): List<String>? {
        val changed = waited.changed + waited.reported.filter { (serial, name) ->
            stamps.isNews(AppStamps.key(serial, name), stampOf(serial, name))
        }.map { it.second }
        return if (waited.all) emptyList() else changed.toList().ifEmpty { null }
    }

    // The list was read. As updated, for those it found changed by itself.
    fun scanned(now: Map<String, String>): List<String>? {
        val ahead = stamps.scanned(now).mapTo(LinkedHashSet(), AppStamps::packageOf)
        if (ahead.isEmpty() || waits { it.copy(changed = it.changed + ahead) }) return null
        return ahead.toList()
    }

    // Whether the list may be read now; else it is once the screen is back.
    fun mayScan(): Boolean = home || !waits { it.copy(scan = true) }

    @Synchronized
    private fun waits(add: (Waited) -> Waited): Boolean {
        if (!shown) waited = add(waited)
        return !shown
    }
}
