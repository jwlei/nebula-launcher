package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.FolderOpen
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PartWrite
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.FolderLooks

// Nebula: how the Folders page's Opens as and the edge under it go back to
// their defaults. Unset, the edge is its way of opening's own (growEdge), so
// neither can go by itself. write: LauncherViewModel.setAll.
internal class FolderOpenResets(
    private val prefs: () -> LauncherPrefs,
    private val write: (List<PrefWrite<*>>) -> Unit
) {

    // The edge goes with it: Bottom picked for Immersive is a card's own
    // edge, so after the way alone it would read as unset and stay stored.
    val opens = RowReset({ a, b -> opening(a) != opening(b) }) { then ->
        write(FolderOpenRows.opensWrites(prefs(), opening(then)) { FolderLooks.page(then).grow })
    }

    // Whether the edge would read otherwise set as in then: another way of
    // opening alone is no other edge.
    val grow = RowReset({ now, then ->
        val look = FolderLooks.page(now)
        look.growEdge != look.copy(grow = FolderLooks.page(then).grow).growEdge
    }) { then ->
        val edge = FolderLooks.page(then).grow
        write(listOf(PartWrite.extras(prefs()) { copy(folderPage = folderPage.copy(grow = edge)) }))
    }

    private fun opening(prefs: LauncherPrefs): FolderOpen = FolderOpenRows.pageOpen(FolderLooks.page(prefs), prefs)
}
