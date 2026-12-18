package com.supernova.launcher.data

// Nebula: which launcher entries the private set (pref lockedApps) covers.
// The set keeps the entry that was picked, as "userSerial/package/class",
// but an app with a second entry in the drawer (Google's "Voice Search")
// opens the same app from there: so one picked entry covers every entry of
// its package for that user, and none in another profile.
object PrivateKeys {

    // Whether the entry `key` is behind the lock.
    fun covers(locked: Set<String>, key: String): Boolean =
        locked.isNotEmpty() && appOf(key) in apps(locked)

    // The "userSerial/package/" each private entry stands for.
    fun apps(locked: Set<String>): Set<String> = locked.mapTo(HashSet(), ::appOf)

    // The stored entries an entry's removal takes out: every one of its
    // package for that user, or the app would stay private through another.
    fun sameApp(locked: Set<String>, key: String): Set<String> =
        appOf(key).let { app -> locked.filterTo(HashSet()) { appOf(it) == app } }

    // Whether a change of the private set turns on Show Private apps in
    // search: at the first private app (none before, some after), while it
    // is off. Whether it was the person who turned it off is not stored, so
    // the bar that says so is the way to know and to turn it off again.
    fun turnsOnSearch(before: Set<String>, after: Set<String>, inSearch: Boolean): Boolean =
        before.isEmpty() && after.isNotEmpty() && !inSearch

    // "userSerial/package/" of a key; a key without a class stands whole.
    fun appOf(key: String): String {
        val second = key.indexOf('/', key.indexOf('/') + 1)
        return if (second < 0) "$key/" else key.substring(0, second + 1)
    }
}
