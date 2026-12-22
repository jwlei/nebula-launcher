package com.supernova.launcher.ui

import android.content.Context
import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.widget.FolderWidgetProvider
import com.supernova.launcher.widget.HostedContent
import com.supernova.launcher.widget.SupernovaWidgetHostView

// Nebula: the launcher's Folder widgets (FolderWidgetProvider): their views,
// what a tap in one does, and the rows of their menu. The host launches and
// opens as it does for an icon on the home screen, a private app's lock and
// all.
class FolderWidgets(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val icons: ItemIcons,
    private val host: Host
) : FolderWidgetView.Taps {

    interface Host {
        // An app, a shortcut, or a folder, which opens its card.
        fun launch(item: LauncherItem, from: View, labeled: Boolean)
        fun openDrawerFolder(folder: DrawerGroup, from: View)
    }

    fun view(widget: SupernovaWidgetHostView): HostedContent =
        FolderWidgetView(context, widget, viewModel, icons, this)

    // The layout, the settings, the apps or their icons changed.
    fun onState() = FolderWidgetViews.redraw()

    fun refreshIcons() = FolderWidgetViews.refreshIcons()

    fun onWallpaperColours() = FolderWidgetViews.recolour()

    override fun open(content: FolderWidgetContent, item: LauncherItem, from: View, labeled: Boolean) {
        val inside = content.folders[item.id]
        if (inside != null) {
            host.openDrawerFolder(inside, from)
            return
        }
        // As on the folder's card: a swipe-to-open folder's tap opens its
        // first app.
        val first = item.takeIf { it.itemType == ItemType.FOLDER && it.swipeToOpen }
            ?.let { viewModel.folderFirstMember(it.id) }
        host.launch(first ?: item, from, labeled && first == null)
    }

    override fun choose(widgetId: Int) = picker(widgetId).choose()

    // provider: the widget the menu is for, which may be any.
    fun addRows(menu: SupernovaPopupMenu, provider: String?, widgetId: Int?) {
        if (widgetId == null || !FolderWidgetProvider.isFolder(provider)) return
        val picker = picker(widgetId)
        menu.addRow(context.getString(R.string.widget_folder_choose), R.drawable.ic_menu_folder_settings) {
            picker.choose()
        }
        if (picker.ownApps) {
            menu.addRow(context.getString(R.string.select_apps), R.drawable.ic_menu_select_apps) {
                picker.selectApps()
            }
        }
    }

    private fun picker(widgetId: Int) = FolderWidgetPicker(context, viewModel, widgetId)
}
