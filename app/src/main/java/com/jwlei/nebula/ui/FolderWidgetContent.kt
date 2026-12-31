package com.jwlei.nebula.ui

import android.content.Context
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.widget.FolderWidgetProvider
import com.jwlei.nebula.widget.FolderWidgetSettings
import com.jwlei.nebula.widget.FolderWidgetSettings.Kind
import com.jwlei.nebula.widget.FolderWidgetSettings.Source

// Nebula: what a Folder widget shows right now. folders: the drawer folders
// among the tiles, by tile id, which open as cards of their own.
data class FolderWidgetContent(
    val state: State,
    val title: String = "",
    val items: List<LauncherItem> = emptyList(),
    val look: FolderLook? = null,
    val folders: Map<String, DrawerGroup> = emptyMap()
) {
    // UNSET: no folder picked yet. GONE: the one picked no longer exists.
    enum class State { SHOWN, UNSET, GONE }

    // What the widget is drawn from: its folder's settings, with the widget's
    // own over them. launcher: everyone's.
    fun prefs(launcher: LauncherPrefs, settings: FolderWidgetSettings): LauncherPrefs {
        val own = FolderLooks.prefs(FolderLooks.prefs(launcher, look), settings.look)
        return own.withFolders { copy(folderLabels = settings.showsLabels(own.folders.folderLabels)) }
    }
}

// Nebula: reads it from the layout, the drawer's groups and the installed apps
// as they stand at each call.
class FolderWidgetContents(private val context: Context, private val viewModel: LauncherViewModel) {

    fun of(widgetId: Int): FolderWidgetContent = of(FolderWidgetSettings.store.of(context, widgetId))

    fun of(settings: FolderWidgetSettings): FolderWidgetContent {
        val source = settings.source ?: return FolderWidgetContent(FolderWidgetContent.State.UNSET)
        return when (source.kind) {
            Kind.HOME -> home(source.id)
            Kind.DRAWER -> drawer(source.id)
            Kind.OWN -> own(source, viewModel.visibleApps(), viewModel::hiddenKey)
        } ?: FolderWidgetContent(FolderWidgetContent.State.GONE)
    }

    private fun home(id: String): FolderWidgetContent? {
        val items = viewModel.state.value.model.items
        val members = FolderCardFollow.homeMembers(items, id) ?: return null
        val folder = items.first { it.id == id }
        return FolderWidgetContent(FolderWidgetContent.State.SHOWN, folder.label, members, folder.folderLook)
    }

    private fun drawer(id: String): FolderWidgetContent? {
        val group = viewModel.drawerGroups().firstOrNull { it.id == id && it.type == DrawerGroupType.FOLDER }
            ?: return null
        val folders = HashMap<String, DrawerGroup>()
        val tiles = viewModel.drawerFolderTiles(group, viewModel.drawerFolderApps(group), folders)
        return FolderWidgetContent(
            FolderWidgetContent.State.SHOWN, group.name, tiles, viewModel.groupFolderLook(id), folders
        )
    }

    // The apps in the folder it shows, the folders inside it too, for its menu's
    // notifications (#39). None for any other widget.
    internal fun notificationSources(provider: String?, widgetId: Int?): List<MenuNotifications.Source> {
        if (widgetId == null || !FolderWidgetProvider.isFolder(provider)) return emptyList()
        val content = of(widgetId)
        return content.items.flatMap { item ->
            val inside = content.folders[item.id]
            when {
                inside != null -> viewModel.drawerFolderBadgeApps(inside, viewModel.drawerFolderApps(inside))
                    .map(MenuNotifications.Source::of)
                item.itemType == ItemType.FOLDER ->
                    viewModel.folderLeaves(item.id).mapNotNull(MenuNotifications.Source::of)
                else -> listOfNotNull(MenuNotifications.Source.of(item))
            }
        }
    }

    companion object {
        // The widget's own folder: its apps in the order they were picked,
        // less any hidden, made private or uninstalled since. Those stay in
        // its settings, so one shown again is back in its place.
        fun own(
            source: Source,
            visible: List<LaunchableApp>,
            keyOf: (LaunchableApp) -> String
        ): FolderWidgetContent {
            val byKey = visible.associateBy(keyOf)
            val tiles = source.apps.distinct().mapNotNull { key -> byKey[key]?.let { appTile(it, key) } }
            return FolderWidgetContent(FolderWidgetContent.State.SHOWN, source.name, tiles)
        }
    }
}
