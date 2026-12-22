package com.supernova.launcher.data

import android.content.pm.PackageManager
import android.util.LruCache

// Nebula: an app updated while the app list is being read (AppCatalog
// .listLaunchableApps). The update's invalidation ran first, then the scan
// wrote the app back as it had read it, and an icon drawn from that stayed
// until a restart: likeliest while the store updates a batch of apps. What
// the scan read of such an app is left out, and the scan the update itself
// starts brings the new one.
internal class AppScanGuard {

    private var scanning = false
    private val updated = HashSet<String>()

    // A scan starts: the map it reads into.
    @Synchronized
    fun <V> begin(): MutableMap<String, V> {
        scanning = true
        updated.clear()
        return mutableMapOf()
    }

    // invalidatePackages took these.
    @Synchronized
    fun updated(packageNames: List<String>) {
        if (scanning) updated += packageNames
    }

    // The scan ends: what it read, without the apps updated meanwhile, whose
    // icons drawn in between go from `icons` too. Keys hold "/package/".
    @Synchronized
    fun <V, I> end(read: Map<String, V>, icons: LruCache<String, I>): Map<String, V> {
        scanning = false
        val stale = stale(read.keys + icons.snapshot().keys, updated)
        stale.forEach(icons::remove)
        return if (stale.isEmpty()) read else read - stale.toSet()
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
