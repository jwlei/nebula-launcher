package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: what a preview draws for the person's own items (the dock, the
// home page's first row, a folder's apps): each one's label and icon as
// the home screen shows them, its own edit's name or none where it hides
// it (LauncherActivity.viewForItem), and a copy of its icon, since the
// cache's instance is shared and a preview sizes it.
internal class ItemSamples(private val context: Context, private val viewModel: LauncherViewModel) {

    private val icons = ItemIcons(context, viewModel)
    private val catalog = viewModel.appCatalog()
    private val apps = viewModel.state.value.apps

    fun of(item: LauncherItem): Pair<String, Drawable?> {
        val app = apps.firstOrNull {
            it.packageName == item.packageName && it.className == item.className && it.userSerial == item.userSerial
        }
        val icon = when (item.itemType) {
            ItemType.FOLDER -> icons.folderPreviewDrawable(item)
            ItemType.SHORTCUT -> icons.intentItemIcon(item) ?: app?.let { catalog.iconFor(it) }
            else -> app?.let { catalog.iconFor(it, viewModel.overrideFor(item)) }
        }
        return label(item, app) to icon?.copied()
    }

    // An app of the drawer's (a drawer folder's member), as its grid has it.
    fun of(app: LaunchableApp): Pair<String, Drawable?> =
        (if (app.hideLabel) "" else app.label) to catalog.iconFor(app)?.copied()

    private fun label(item: LauncherItem, app: LaunchableApp?): String {
        val edit = viewModel.overrideFor(item)
        if (edit?.hideLabel == true) return ""
        return edit?.customLabel ?: item.shownLabel.ifEmpty { app?.label.orEmpty() }
    }

    private fun Drawable.copied(): Drawable = constantState?.newDrawable(context.resources)?.mutate() ?: this
}
