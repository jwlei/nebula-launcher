package com.supernova.launcher.data

import com.supernova.launcher.data.imports.IntentText

// Nebula: what an app that became private leaves on the home screen: its
// icons and its shortcuts there, in the dock and in folders. `key` is the
// private set's ("userSerial/package/class"), and one entry stands for the
// whole app (PrivateKeys). A widget of it stays, as it was put there for
// what it shows.
internal object PrivateCopies {

    // ownSerial: the profile the launcher runs in.
    fun ids(model: LauncherModel, key: String, ownSerial: Long): List<String> {
        val app = PrivateKeys.appOf(key)
        return model.items.filter { appOf(it, ownSerial) == app }.map { it.id }
    }

    // The home screen without them, folders giving way as they do for any
    // icon taken out (ItemRemoval).
    fun removed(model: LauncherModel, key: String, ownSerial: Long): LauncherModel =
        ids(model, key, ownSerial).fold(model) { left, id -> ItemRemoval.removed(left, id) }

    // "userSerial/package/" of the app an icon opens. One kept as an intent
    // (one of an app's activities, a shortcut from before Android had its
    // own) names its app only there, and opens in the launcher's profile.
    private fun appOf(item: LauncherItem, ownSerial: Long): String? {
        if (item.itemType != ItemType.APP && item.itemType != ItemType.SHORTCUT) return null
        return item.packageName?.let { "${item.userSerial}/$it/" }
            ?: IntentText.parse(item.intentUri)?.targetPackage?.let { "$ownSerial/$it/" }
    }
}
