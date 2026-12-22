package com.supernova.launcher.ui

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderPlaces
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LabelOrder
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.widget.FolderWidgetSettings
import com.supernova.launcher.widget.FolderWidgetSettings.Kind
import com.supernova.launcher.widget.FolderWidgetSettings.Source

// Nebula: which folder a Folder widget shows (FolderWidgetSettings.source):
// one of the home screen's, the dock's or the app drawer's, picked from a
// list, or one of the widget's own, its name and apps ticked in the
// checklist every folder's Select apps uses. From the widget itself while it
// has none, and from its page. onChanged: after each pick is stored and the
// widget drawn again.
class FolderWidgetPicker(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val widgetId: Int,
    private val onChanged: () -> Unit = {}
) {

    // A row of the list; no source for New folder, which makes one.
    private class Choice(val label: String, val source: Source?)

    private val unnamed: String get() = context.getString(R.string.folder)
    private val look: PickerLook get() = PickerLook.of(context, viewModel.state.value.prefs)

    // Whether it shows a folder of its own, whose apps are picked here.
    val ownApps: Boolean get() = source()?.kind == Kind.OWN

    private fun source(): Source? = FolderWidgetSettings.store.of(context, widgetId).source

    fun choose() {
        val choices = listOf(Choice(context.getString(R.string.widget_folder_new), null)) +
            homeFolders() + drawerFolders()
        val now = source()
        // One of its own is in no list, so nothing is marked then.
        val selected = if (now == null) NONE else choices.indexOfFirst { it.source == now }
        PickSheet(look, context.getString(R.string.widget_folder_choose), choices.map { it.label })
            .one(selected) { index ->
                val picked = choices[index].source
                if (picked == null) tickApps(null) else save(picked)
            }
    }

    // Its own folder's name and apps; nothing for any other folder, which
    // is edited where it is.
    fun selectApps() {
        source()?.takeIf { it.kind == Kind.OWN }?.let(::tickApps)
    }

    // Whether an app can go from its own folder: not the last one, as there
    // is never an empty one.
    fun canRemove(key: String): Boolean = ownApps && source()?.apps.orEmpty().let { key in it && it.size > 1 }

    // What saves its folder's icons (their ids) in a new order, by hand
    // (FolderWidgetArrange). Null where they can't be moved about, as on the
    // folder's card: under a locked layout, and a drawer folder's under Lock
    // app drawer.
    fun arranger(): ((List<String>) -> Unit)? {
        val prefs = viewModel.state.value.prefs
        val from = source()
        val locked = prefs.desktopLocked || (from?.kind == Kind.DRAWER && DrawerExtras.of(prefs).locked)
        if (from == null || locked) return null
        return when (from.kind) {
            Kind.HOME -> { ids -> viewModel.reorderFolder(from.id, ids) }
            Kind.DRAWER -> { keys -> viewModel.reorderDrawerFolder(from.id, keys) }
            Kind.OWN -> { keys -> save(from.arranged(keys)) }
        }
    }

    // Takes it out. What is returned puts the folder back as it was.
    fun remove(key: String): () -> Unit {
        val own = source() ?: return {}
        save(own.copy(apps = own.apps - key))
        return { save(own) }
    }

    // The home screen's and the dock's, and the folders inside those, by name.
    private fun homeFolders(): List<Choice> {
        val folders = viewModel.state.value.model.items.filter { it.itemType == ItemType.FOLDER }
        return LabelOrder.sorted(folders) { context.shownFolderName(it.label) }.map { folder ->
            Choice(
                context.getString(R.string.widget_folder_on_home, context.shownFolderName(folder.label)),
                Source(Kind.HOME, id = folder.id)
            )
        }
    }

    // The app drawer's with something in them, in the drawer's order.
    private fun drawerFolders(): List<Choice> {
        val groups = viewModel.drawerGroups()
        return viewModel.drawerFolderGroups().filter(viewModel::drawerFolderHasContent).map { group ->
            Choice(
                context.getString(R.string.widget_folder_in_drawer, FolderPlaces.fullName(group, groups)),
                Source(Kind.DRAWER, id = group.id)
            )
        }
    }

    // own: the widget's folder as it is, null for a new one. Saved with no
    // app in it, nothing changes: there is never an empty one (NewFolder).
    private fun tickApps(own: Source?) {
        val apps = viewModel.visibleApps()
        val listed = apps.map(viewModel::hiddenKey)
        val before = own?.apps.orEmpty()
        val ticked = BooleanArray(apps.size) { listed[it] in before }
        AppChecklist(look, apps, ticked, viewModel.appCatalog()::iconFor, LaunchableApp::label)
            .showRenamable(own?.name?.ifBlank { null } ?: unnamed) { ticks, typed ->
                val picked = OwnFolderApps.after(before, listed, ticks)
                if (picked.isNotEmpty()) save(Source(Kind.OWN, name = typed.ifBlank { unnamed }, apps = picked))
            }
    }

    // Over the settings as they are now, which may have changed while the
    // list was open.
    private fun save(source: Source) {
        val now = FolderWidgetSettings.store.of(context, widgetId)
        if (now.source == source) return
        FolderWidgetSettings.store.save(context, widgetId, now.copy(source = source))
        FolderWidgetViews.redraw(widgetId)
        onChanged()
    }

    private companion object {
        const val NONE = -1
    }
}

// Nebula: the apps of a Folder widget's own folder after its checklist.
internal object OwnFolderApps {

    // before: its apps' keys, in its order. listed: the checklist's apps,
    // ticks beside them. An app the list didn't have (hidden, private or
    // uninstalled since) stays where it is, as it couldn't be unticked;
    // the newly ticked ones go last, in the list's order.
    fun after(before: List<String>, listed: List<String>, ticks: BooleanArray): List<String> {
        val ticked = listed.filterIndexed { index, _ -> ticks[index] }.toSet()
        val unticked = listed.toSet() - ticked
        return before.filterNot { it in unticked } + (ticked - before.toSet())
    }
}
