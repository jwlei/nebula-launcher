package com.supernova.launcher.modes

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.NestedFolders

// The A-Z list's dock: one of its own, which starts as the grid's.
object ListDock {

    // With the grid's dock copied into the list's home screen, unless that
    // has something in its dock already. The copies are items of their own,
    // so taking one out leaves the grid's dock as it is.
    fun filled(model: LauncherModel, newId: () -> String): LauncherModel {
        fun fill(list: LauncherModel): LauncherModel {
            val has = list.items.any { it.container == ContainerType.DOCK }
            return if (has) list else list.copy(items = list.items + copies(LauncherModes.grid(model).items, newId))
        }
        val stored = model.layouts[LauncherMode.LIST.name]
        return when {
            LauncherModes.modeOf(model) == LauncherMode.LIST -> fill(model)
            stored == null -> model
            else -> {
                val filled = fill(model.showing(stored)).layout()
                model.copy(layouts = model.layouts + (LauncherMode.LIST.name to filled))
            }
        }
    }

    // The dock's items and, for its folders, all they hold.
    private fun copies(items: List<LauncherItem>, newId: () -> String): List<LauncherItem> {
        val dock = items.filter { it.container == ContainerType.DOCK }
        val held = dock.filter { it.itemType == ItemType.FOLDER }.flatMap { NestedFolders.contents(items, it.id) }
        val ids = (dock + held).associate { it.id to newId() }
        return (dock + held).map { it.copy(id = ids.getValue(it.id), folderId = it.folderId?.let(ids::get)) }
    }
}
