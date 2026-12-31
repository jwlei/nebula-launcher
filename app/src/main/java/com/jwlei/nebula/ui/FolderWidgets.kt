package com.jwlei.nebula.ui

import android.content.Context
import android.view.View
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.WidgetStacks
import com.jwlei.nebula.widget.FolderWidgetProvider
import com.jwlei.nebula.widget.HostedContent
import com.jwlei.nebula.widget.NebulaWidgetHostView

// Nebula: the launcher's Folder widgets (FolderWidgetProvider): their views,
// what a tap and a hold in one do, and the rows of their menu. The host
// launches, opens and shows menus as it does for an icon on the home screen
// or in a folder's card, a private app's lock and all.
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

        // An icon held: the menu it has in its folder's card, more adding its
        // rows last, and the drag that follows once the finger moves.
        fun holdMember(folder: LauncherItem, member: LauncherItem, from: View, more: (NebulaPopupMenu) -> Unit)
        fun holdApp(app: LaunchableApp, from: View, more: (NebulaPopupMenu) -> Unit)
        fun holdDrawerFolder(folder: DrawerGroup, from: View, more: (NebulaPopupMenu) -> Unit)

        // The icon just held moves about among the others first, its picture
        // drawn in this layer (FolderWidgetArrange).
        val arrangeLayer: DragLayer
        fun arrange(drag: LiveDragController.WindowDrag)

        // Edit mode takes any hold on a page, to move the page. True: it did.
        fun holdMovesPage(widget: LauncherItem, from: View): Boolean
        fun openWidgetMenu(widget: LauncherItem, from: View)

        // An app was taken out of a widget's own folder: the Undo bar.
        fun offerUndo(undo: () -> Unit)
    }

    fun view(widget: NebulaWidgetHostView): HostedContent =
        FolderWidgetView(context, widget, viewModel, icons, this)

    // The layout, the settings, the apps or their icons changed.
    fun onState() = FolderWidgetViews.redraw()

    fun refreshIcons(shows: (LauncherItem) -> Boolean) = FolderWidgetViews.refreshIcons(shows)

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

    override fun hold(widget: FolderWidgetView, content: FolderWidgetContent, item: LauncherItem, from: View) {
        val widgetId = widget.widgetId
        val items = viewModel.state.value.model.items
        // None for a widget that isn't on a page (a favorite of the A-Z list).
        val placed = items.firstOrNull { it.itemType == ItemType.WIDGET && widgetId in WidgetStacks.ids(it) }
        if (placed != null && host.holdMovesPage(placed, from)) return
        val more = { menu: NebulaPopupMenu -> addIconRows(menu, picker(widgetId), item, placed, from) }
        val drawerFolder = content.folders[item.id]
        val homeFolder = items.firstOrNull { it.id == item.folderId }
        when {
            drawerFolder != null -> host.holdDrawerFolder(drawerFolder, from, more)
            homeFolder != null -> host.holdMember(homeFolder, item, from, more)
            else -> item.toLaunchableApp()?.let { host.holdApp(it, from, more) }
        }
        widget.arrangeDrag(host.arrangeLayer)?.let(host::arrange)
    }

    // The way out of the widget's own folder, which no other menu has, and
    // the way to the widget's menu, for a widget so full of icons that there
    // is nowhere beside them to hold.
    private fun addIconRows(
        menu: NebulaPopupMenu, picker: FolderWidgetPicker, item: LauncherItem, widget: LauncherItem?, from: View
    ) {
        if (picker.canRemove(item.id)) {
            val remove = DesktopLock.guarded(context, viewModel) { host.offerUndo(picker.remove(item.id)) }
            menu.addRow(context.getString(R.string.remove), R.drawable.ic_menu_remove_item, remove, MenuPlace.REMOVE)
        }
        if (widget == null) return
        menu.addRow(context.getString(R.string.widget_folder_menu), R.drawable.ic_menu_settings, MenuPlace.CONTEXT) {
            host.openWidgetMenu(widget, from)
        }
    }

    override fun choose(widgetId: Int) = picker(widgetId).choose()

    // provider: the widget the menu is for, which may be any.
    fun addRows(menu: NebulaPopupMenu, provider: String?, widgetId: Int?) {
        if (widgetId == null || !FolderWidgetProvider.isFolder(provider)) return
        val picker = picker(widgetId)
        val choose = DesktopLock.guarded(context, viewModel) { picker.choose() }
        menu.addRow(
            context.getString(R.string.widget_folder_choose), R.drawable.ic_menu_folder_settings, choose
        )
        if (picker.ownApps) {
            val select = DesktopLock.guarded(context, viewModel) { picker.selectApps() }
            menu.addRow(context.getString(R.string.select_apps), R.drawable.ic_menu_select_apps, select)
        }
    }

    private fun picker(widgetId: Int) = FolderWidgetPicker(context, viewModel, widgetId)
}
