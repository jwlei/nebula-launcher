package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherModel

// Nebula: every item id a model still holds: the home screen shown, folder
// members included, and the other modes' and screens' kept beside it. What
// the home screen caches by item id (its last icons) keeps these alone, so
// a removed item's picture doesn't stay for the life of the launcher.
internal object LiveItemIds {

    fun of(model: LauncherModel): Set<String> {
        val others = model.layouts.values + model.screens.values.flatMap { it.layouts.values + it.home }
        return (model.items + others.flatMap { it.items }).mapTo(HashSet()) { it.id }
    }
}
