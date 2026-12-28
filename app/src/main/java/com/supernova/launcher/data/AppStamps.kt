package com.supernova.launcher.data

import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Process
import android.os.UserHandle

// Nebula: what each package was as the app list was last read: when it was
// updated, and its launcher activities with the file they come from. The phone
// reports a change for every part an app switches on or off in itself, and most
// of them change nothing here.
//
// Each view model has its own, by "serial/package": another's scan would take
// the news from it. Any thread.
internal class AppStamps {

    private var known: Map<String, String>? = null

    // Reported since, with their icons on the way out already.
    private val taken = HashMap<String, String?>()

    // Whether a package reported as changed is another than the scan knew. now:
    // null where it has nothing to list. Before the first scan, all are.
    @Synchronized
    fun isNews(key: String, now: String?): Boolean {
        val last = known
        val same = (last != null && last[key] == now) || (key in taken && taken[key] == now)
        if (!same) taken[key] = now
        return !same
    }

    // The app list was read. Returns the packages it found changed ahead of the
    // phone's word for it, which then is no news any more: their old icons
    // have to go now. One not there before has none.
    @Synchronized
    fun scanned(now: Map<String, String>): Set<String> {
        val before = known.orEmpty()
        val ahead = now.filter { (key, stamp) ->
            val last = before[key]
            last != null && last != stamp && taken[key] != stamp
        }.keys
        known = now
        taken.entries.removeAll { now[it.key] == it.value }
        return ahead
    }

    companion object {
        fun key(userSerial: Long, packageName: String) = "$userSerial/$packageName"

        fun packageOf(key: String) = key.substringAfter('/')

        // activities: class name to the file it is in. Their names are left out:
        // a new language changes them all, and lists the apps again by itself.
        fun of(updateTime: Long, activities: List<Pair<String, String?>>): String? =
            if (updateTime == 0L && activities.isEmpty()) {
                null
            } else {
                activities.map { (name, file) -> "$name@$file" }.sorted().joinToString("|", prefix = "$updateTime|")
            }
    }
}

// Nebula: reads them from the phone: all at once for a scan, or one alone.
class StampReader internal constructor(
    private val pm: PackageManager,
    private val launcherApps: LauncherApps,
    private val userFor: (Long) -> UserHandle?,
    private val serialFor: (UserHandle) -> Long
) {
    // Each app with its package's last update, read in one call: LauncherActivityInfo
    // has only the install time. Read in the launcher's own profile, so an app only
    // in the work profile or the private space keeps its install time.
    fun withUpdateTimes(
        apps: List<LaunchableApp>,
        read: Collection<LauncherActivityInfo>,
        onStamps: (Map<String, String>) -> Unit
    ): List<LaunchableApp> {
        val updated = runCatching { pm.getInstalledPackages(0).associate { it.packageName to it.lastUpdateTime } }
            .getOrDefault(emptyMap())
        if (updated.isNotEmpty()) onStamps(of(read, updated))
        return apps.map { it.copy(updateTime = maxOf(it.installTime, updated[it.packageName] ?: 0L)) }
    }

    // updateTimes: of every package in the launcher's own profile, so also of
    // one with nothing to launch, as an icon pack may be.
    private fun of(read: Collection<LauncherActivityInfo>, updateTimes: Map<String, Long>): Map<String, String> {
        val own = "${serialFor(Process.myUserHandle())}/"
        val listed = read.groupBy { AppStamps.key(serialFor(it.user), it.componentName.packageName) }
        return (listed.keys + updateTimes.keys.map { own + it }).mapNotNull { key ->
            val time = if (key.startsWith(own)) updateTimes[AppStamps.packageOf(key)] else null
            AppStamps.of(time ?: 0L, listed[key].orEmpty().map(::activity))?.let { key to it }
        }.toMap()
    }

    // As the scan would read it now.
    fun of(userSerial: Long, packageName: String): String? {
        val activities = userFor(userSerial)
            ?.let { runCatching { launcherApps.getActivityList(packageName, it) }.getOrNull() }.orEmpty()
        val time = if (userSerial == serialFor(Process.myUserHandle())) pm.updateStamp(packageName) else 0L
        return AppStamps.of(time, activities.map(::activity))
    }

    private fun activity(info: LauncherActivityInfo): Pair<String, String?> =
        info.componentName.className to info.applicationInfo.sourceDir
}
