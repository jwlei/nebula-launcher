package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.modes.LauncherModes

// Nebula: every item id a model still holds: the home screen shown, folder
// members included, and the other modes' and screens' kept beside it. What
// the home screen caches by item id (its last icons) keeps these alone, so
// a removed item's picture doesn't stay for the life of the launcher.
internal object LiveItemIds {

    fun of(model: LauncherModel): Set<String> = LauncherModes.itemsOf(model).mapTo(HashSet()) { it.id }
}
