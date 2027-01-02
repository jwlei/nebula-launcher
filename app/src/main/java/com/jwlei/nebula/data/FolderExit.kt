package com.jwlei.nebula.data

// Nebula: an app let go in the drawer's list out of an open drawer folder
// (DrawerFolderDrag), to the groups as stored. Pure, for tests.
object FolderExit {

    // What a folder holds, by its key, taken out of it and let go in a tab's
    // list (the tab's id; null for All, which is no group). Either becomes the
    // user's, as any hand-made change to a smart group does.
    fun takenOut(groups: List<DrawerGroup>, key: String, folder: String, tab: String?): List<DrawerGroup> =
        groups.map {
            when (it.id) {
                folder -> it.copy(members = it.members - key, smart = false)
                tab -> it.copy(members = it.members + key, smart = false)
                else -> it
            }
        }

    // Undo of that: what those two held before, and in which order. What else
    // has changed in them since, as a name, stays.
    fun putBack(groups: List<DrawerGroup>, before: List<DrawerGroup>): List<DrawerGroup> {
        val held = before.associateBy { it.id }
        return groups.map { now ->
            held[now.id]?.let { now.copy(members = it.members, memberOrder = it.memberOrder, smart = it.smart) } ?: now
        }
    }
}
