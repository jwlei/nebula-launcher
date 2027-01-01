package com.jwlei.nebula.ui

import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.LauncherItem

// Nebula: an app or folder held on the drawer's Home screen plate while Lock
// home was on, added once it is unlocked.
internal object HeldToHome {

    // The way back; null for what has no place on the home screen.
    fun add(viewModel: LauncherViewModel, payload: DragPayload, spot: LauncherViewModel.FreeSpot): (() -> Unit)? {
        val before = viewModel.state.value.model.items.mapTo(HashSet()) { it.id }
        when (payload) {
            is DragPayload.DrawerApp -> viewModel.addAppToWorkspace(payload.app, spot.page, spot.cellX, spot.cellY)
            is DragPayload.DrawerFolder ->
                viewModel.addFolderToWorkspace(payload.group, payload.apps, spot.page, spot.cellX, spot.cellY)
            else -> return null
        }
        return { added(viewModel.state.value.model.items, before, spot)?.let { viewModel.removeItem(it.id) } }
    }

    // Found by its cell, as it gets its id only when it is stored: nothing that
    // was there before, so an item moved onto that cell since is left alone.
    internal fun added(items: List<LauncherItem>, before: Set<String>, spot: LauncherViewModel.FreeSpot) =
        items.firstOrNull {
            it.id !in before && it.container == ContainerType.WORKSPACE &&
                it.page == spot.page && it.cellX == spot.cellX && it.cellY == spot.cellY
        }
}
