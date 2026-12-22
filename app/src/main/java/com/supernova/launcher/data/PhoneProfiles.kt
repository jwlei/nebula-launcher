package com.supernova.launcher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.os.UserManager

// Nebula: the profiles of the phone a backup is restored on, by number, and
// which of them a number in the backup means. mine: this user's own, its
// work profiles, private space and dual apps. taken: whether any user of the
// phone has a number, a guest or a second user among them.
internal class PhoneProfiles(
    private val mine: Set<Long>,
    private val work: Set<Long>,
    private val taken: (Long) -> Boolean
) {
    // The number here for one in a backup. [named]: the work profiles the
    // backup says it had, the only ones then changed; null for an older one
    // and for another launcher's, where any number that is no profile of
    // this user's is. It becomes the one work profile here that isn't the
    // backup's own too. A backup from this phone comes back as it was.
    fun serialFor(stored: Long, named: Set<Long>?): Long {
        val elsewhere = if (named == null) stored != MAIN && stored !in mine else stored in named && stored !in work
        return if (elsewhere) (work - named.orEmpty()).singleOrNull() ?: unplaced(stored) else stored
    }

    // With no one profile to stand for it, its apps are missing. A number
    // nobody has says so by itself, and still fits a work profile made with
    // it later; one that is someone else's here would pass for theirs.
    private fun unplaced(stored: Long): Long = if (taken(stored)) NOWHERE else stored

    companion object {
        private const val MAIN = 0L

        // No profile's number on any phone.
        const val NOWHERE = -1L

        // Null where the system has no word on its profiles.
        fun of(context: Context): PhoneProfiles? = asked(context) { users, apps ->
            // Both lists: which of them has a private space goes by whether
            // Nebula is the home app.
            val mine = (users.userProfiles + apps.profiles).mapTo(HashSet(), users::getSerialNumberForUser)
            PhoneProfiles(mine, workOf(users, apps)) { users.getUserForSerialNumber(it) != null }
        }

        // The work profiles here, for a backup to name.
        fun workOf(context: Context): Set<Long>? = asked(context) { users, apps -> workOf(users, apps) }

        private fun <T> asked(context: Context, answer: (UserManager, LauncherApps) -> T): T? {
            val users = context.getSystemService(UserManager::class.java)
            val apps = context.getSystemService(LauncherApps::class.java)
            return if (users == null || apps == null) null else answer(users, apps)
        }

        private fun workOf(users: UserManager, apps: LauncherApps): Set<Long> =
            ProfileState(apps, users, users::getSerialNumberForUser).workUsers()
                .mapTo(HashSet(), users::getSerialNumberForUser)
    }
}
