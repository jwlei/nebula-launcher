package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderOpen
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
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
        write(FolderOpenRows.opensWrites(prefs(), opening(then), FolderLooks.page(then).grow))
    }

    // Whether the edge would read otherwise set as in then: another way of
    // opening alone is no other edge.
    val grow = RowReset({ now, then ->
        val look = FolderLooks.page(now)
        look.growEdge != look.copy(grow = FolderLooks.page(then).grow).growEdge
    }) { then ->
        val extras = DrawerExtras.of(prefs())
        val page = extras.folderPage.copy(grow = FolderLooks.page(then).grow)
        write(listOf(PrefWrite(Pref.drawerExtras, extras.copy(folderPage = page).encode())))
    }

    private fun opening(prefs: LauncherPrefs): FolderOpen = FolderOpenRows.pageOpen(FolderLooks.page(prefs), prefs)
}
