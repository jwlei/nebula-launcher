package com.supernova.launcher.data

import com.supernova.launcher.data.imports.IntentText
import com.supernova.launcher.modes.HomePlace
import com.supernova.launcher.modes.LauncherModes

// Nebula: what an app that became private leaves on the home screen: its icons
// and shortcuts there, in the dock and in folders, and on the home screens of
// landscape, an unfolded phone and the other launcher styles. `key` is the private set's
// ("userSerial/package/class"), one entry for the whole app (PrivateKeys). Its
// widgets stay, put there for what they show.
internal object PrivateCopies {

    // Whether any home screen has one. ownSerial: the profile the launcher
    // runs in.
    fun any(model: LauncherModel, key: String, ownSerial: Long): Boolean =
        LauncherModes.itemsOf(model).any { opens(it, key, ownSerial) }

    // Every home screen without them, and what each that had any lost, for
    // one Undo of them all.
    fun removedEverywhere(model: LauncherModel, key: String, ownSerial: Long): Pair<LauncherModel, List<ItemChange>> {
        val changes = ArrayList<ItemChange>()
        val left = HomePlace.all(model).fold(model) { now, home ->
            home.edited(now) { had ->
                removed(had, key, ownSerial).also { if (it != had) changes += ItemChange.between(had, it, home) }
            }
        }
        return left to changes
    }

    // The one that shows.
    fun ids(model: LauncherModel, key: String, ownSerial: Long): List<String> =
        model.items.filter { opens(it, key, ownSerial) }.map { it.id }

    // The home screen without them, folders giving way as they do for any
    // icon taken out (ItemRemoval).
    fun removed(model: LauncherModel, key: String, ownSerial: Long): LauncherModel =
        ids(model, key, ownSerial).fold(model) { left, id -> ItemRemoval.removed(left, id) }

    private fun opens(item: LauncherItem, key: String, ownSerial: Long): Boolean =
        appOf(item, ownSerial) == PrivateKeys.appOf(key)

    // "userSerial/package/" of the app an icon opens. One kept as an intent
    // (one of an app's activities, a shortcut from before Android had its
    // own) names its app only there, and opens in the launcher's profile.
    private fun appOf(item: LauncherItem, ownSerial: Long): String? {
        if (item.itemType != ItemType.APP && item.itemType != ItemType.SHORTCUT) return null
        return item.packageName?.let { "${item.userSerial}/$it/" }
            ?: IntentText.parse(item.intentUri)?.targetPackage?.let { "$ownSerial/$it/" }
    }
}
