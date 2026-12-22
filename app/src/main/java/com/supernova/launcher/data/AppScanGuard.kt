package com.supernova.launcher.data

import android.content.pm.PackageManager
import android.util.LruCache

// Nebula: an app updated while the app list is being read (AppCatalog
// .listLaunchableApps). The update's invalidation ran first, then the scan
// wrote the app back as it had read it, and an icon drawn from that stayed
// until a restart: likeliest while the store updates a batch of apps. What
// the scan read of such an app is left out, and the scan the update itself
// starts brings the new one. The home screen and Settings each scan the one
// catalog, and may at once: each scan has its own record of what was updated,
// so one that starts or ends takes nothing from the other's.
internal class AppScanGuard {

    // One scan under way: what it has read, and the apps updated since it began.
    class Scan<V> {
        val read = mutableMapOf<String, V>()
        internal val updated = HashSet<String>()
    }

    private val scans = HashSet<Scan<*>>()

    @Synchronized
    fun <V> begin(): Scan<V> = Scan<V>().also { scans += it }

    // invalidatePackages took these.
    @Synchronized
    fun updated(packageNames: List<String>) = scans.forEach { it.updated += packageNames }

    // The scan ends: what it read, without the apps updated meanwhile, whose
    // icons drawn in between go from `icons` too. Keys hold "/package/".
    fun <V, I> end(scan: Scan<V>, icons: LruCache<String, I>): Map<String, V> {
        val stale = finish(scan, scan.read.keys + icons.snapshot().keys)
        stale.forEach(icons::remove)
        return if (stale.isEmpty()) scan.read else scan.read - stale.toSet()
    }

    // The scan ends: which of `keys` are of an app updated since it began.
    @Synchronized
    fun finish(scan: Scan<*>, keys: Collection<String>): List<String> {
        scans -= scan
        return stale(keys, scan.updated)
    }

    companion object {
        fun stale(keys: Collection<String>, updated: Set<String>): List<String> {
            val markers = updated.map { "/$it/" }
            return keys.filter { key -> markers.any(key::contains) }
        }
    }
}

// A package's last update, 0 where it has none: what its icons were drawn
// from changes with it.
internal fun PackageManager.updateStamp(packageName: String?): Long =
    packageName?.let { runCatching { getPackageInfo(it, 0).lastUpdateTime }.getOrNull() } ?: 0L
