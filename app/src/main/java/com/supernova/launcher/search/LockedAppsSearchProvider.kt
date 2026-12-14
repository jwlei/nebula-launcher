package com.supernova.launcher.search

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.appcompat.content.res.AppCompatResources
import com.supernova.launcher.R
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: the Private apps (ui/AppLock) as one search row, found by their name
// as the private space is, so they can be reached wherever there is a search.
// label is the row's name, null while there are none.
class LockedAppsSearchProvider(
    private val label: () -> String?,
    private val icon: () -> Drawable?
) : SearchProvider {

    override val id: String = "locked_apps"

    override fun search(query: String): List<SearchResult> {
        val name = label()?.takeIf { PrivateSpaceSearchProvider.matches(it, query) } ?: return emptyList()
        return listOf(
            SearchResult.Folder(itemId = null, groupId = null, label = name, icon = icon(), lockedApps = true)
        )
    }

    companion object {
        fun of(context: Context, viewModel: LauncherViewModel) = LockedAppsSearchProvider(
            label = { context.getString(R.string.locked_apps).takeIf { viewModel.lockedAppsForCard().isNotEmpty() } },
            icon = {
                AppCompatResources.getDrawable(context, R.drawable.ic_action_lock)
                    ?.let(viewModel.appCatalog()::renderActionTile)
            }
        )
    }
}
