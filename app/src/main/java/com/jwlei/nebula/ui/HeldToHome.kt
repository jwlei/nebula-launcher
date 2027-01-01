package com.jwlei.nebula.ui

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.LauncherItem

// Nebula: an app or folder let go on the drawer's Home screen plate, or held
// there while Lock home was on and added once it is unlocked.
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

    // Where it went. page: the one in view behind the drawer.
    fun said(context: Context, spot: LauncherViewModel.FreeSpot, page: Int): String =
        if (spot.page == page) context.getString(R.string.added_to_home)
        else context.getString(R.string.added_to_page, spot.page + 1)

    // Found by its cell, as it gets its id only when it is stored: nothing that
    // was there before, so an item moved onto that cell since is left alone.
    internal fun added(items: List<LauncherItem>, before: Set<String>, spot: LauncherViewModel.FreeSpot) =
        items.firstOrNull {
            it.id !in before && it.container == ContainerType.WORKSPACE &&
                it.page == spot.page && it.cellX == spot.cellX && it.cellY == spot.cellY
        }
}
