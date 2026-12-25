package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.IconGesture
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.SwipeIcon
import com.supernova.launcher.data.gestureLabel
import com.supernova.launcher.data.gestureTarget
import com.supernova.launcher.ui.FolderEditSheet.IconChoice
import com.supernova.launcher.ui.settings.FolderTarget

// Nebula: a folder placed on the home screen or in its dock, or a launcher
// action, which has a name and an icon as a folder has, for the Edit sheet
// (EditableFolder). All of it is on its item: its name, icon and Hide label
// commit with Save, Swipe to open folder and its swipes at once.
internal class PlacedFolder(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val item: LauncherItem,
    // The host's swipe action picker, calling back with the chosen label
    // (null = cleared) so the row needn't wait for the model write.
    private val onEditSwipe: (IconGesture, onPicked: (String?, String?) -> Unit) -> Unit
) : EditableFolder {
    private val isFolder = item.itemType == ItemType.FOLDER
    private val icons = ItemIcons(context, viewModel)

    // Read live, so a re-open shows what a just-committed pick left.
    private fun live(): LauncherItem? = viewModel.state.value.model.items.firstOrNull { it.id == item.id }

    override val name: String get() = item.label
    override val icon get() = IconChoice(item.customIconPack, item.customIconName, item.iconBase64, item.iconRaw)
    override val hideLabel: Boolean? get() = item.hideLabel.takeIf { isFolder }

    // As it sits, on its dock's panel or not.
    override val place: EditPreviewLook.Place get() = EditPreviewLook.Place.of(item)

    // In its own order; a launcher action has no app icon to offer.
    override val pickerApps: List<LaunchableApp>
        get() {
            if (!isFolder) return emptyList()
            val apps = viewModel.state.value.apps
            return viewModel.folderMembers(item.id).filter { it.itemType == ItemType.APP }.mapNotNull { member ->
                apps.firstOrNull {
                    it.packageName == member.packageName && it.className == member.className &&
                        it.userSerial == member.userSerial
                }
            }
        }

    override val style: EditableFolder.Style?
        get() = EditableFolder.Style(FolderTarget.Placed(item.id)) { FolderLook.of(live()?.folderLook) }
            .takeIf { isFolder }

    override val swipeToOpen: Boolean get() = live()?.swipeToOpen ?: item.swipeToOpen
    override val swipeIcon: SwipeIcon get() = FolderLooks.swipeIcon(viewModel.state.value.prefs, live()?.folderLook)

    private fun withSwipeIcon(icon: SwipeIcon): FolderLook =
        FolderLooks.withSwipeIcon(viewModel.state.value.prefs, live()?.folderLook, icon)

    // A locked desktop keeps the name and icon editable but hides the swipe
    // rows, as an app's Edit does.
    override val swipes: EditableFolder.Swipes?
        get() = EditableFolder.Swipes(
            label = { live()?.gestureLabel(it) },
            target = { live()?.gestureTarget(it) },
            onEdit = onEditSwipe,
            toOpen = EditableFolder.ToOpen(
                opens = { it },
                setIcon = { icon -> withSwipeIcon(icon).also { viewModel.setFolderLook(item.id, it) } }
            ) { viewModel.setFolderSwipeToOpen(item.id, it) }.takeIf { isFolder }
        ).takeUnless { viewModel.state.value.prefs.desktopLocked }

    override fun named(typed: String): String = FolderEdits.placedName(item, typed)

    override fun shown(name: String): String = if (isFolder) context.shownFolderName(name) else name

    // With none of its own and Swipe to open folder on, its first item's or
    // its preview, as picked.
    override fun drawn(icon: IconChoice, swipeToOpen: Boolean, swipeIcon: SwipeIcon): Drawable? {
        val drawn = item.copy(
            customIconPack = icon.pack, customIconName = icon.name, iconBase64 = icon.photo,
            iconRaw = icon.savedRaw, swipeToOpen = swipeToOpen, folderLook = withSwipeIcon(swipeIcon)
        )
        return if (isFolder) icons.folderPreviewDrawable(drawn) else icons.intentItemIcon(drawn)
    }

    override fun save(edit: EditableFolder.Edit) = FolderEdits.placed(item, edit).forEach { write ->
        when (write) {
            is FolderWrite.Rename -> if (isFolder) {
                viewModel.renameFolder(item.id, write.name)
            } else {
                viewModel.renameShortcut(item.id, write.name)
            }
            is FolderWrite.HideLabel -> viewModel.setFolderHideLabel(item.id, write.hide)
            is FolderWrite.Icon -> viewModel.setFolderIcon(item.id, write.pack, write.name, write.photo)
            is FolderWrite.IconRaw -> viewModel.setFolderIconRaw(item.id, write.raw)
        }
    }
}
