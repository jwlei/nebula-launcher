package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.SwipeIcon
import com.supernova.launcher.data.opensOnSwipe
import com.supernova.launcher.data.withSwipeOpen
import com.supernova.launcher.ui.FolderEditSheet.IconChoice
import com.supernova.launcher.ui.settings.FolderTarget

// Nebula: a drawer folder for the Edit sheet (EditableFolder). Its name and
// icon are its group's, shared by every place the group shows. Opened from the
// drawer's dock (docked) it also has what its icon has there, kept with the
// dock (DrawerDock): the preview with the dock round it, Hide label, Swipe to
// open folder, swipes and double tap. Without, it is its name and icon, the
// Icon row showing the icon.
internal class GroupFolder(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val group: DrawerGroup,
    private val docked: FolderEditSheet.Docked?
) : EditableFolder {
    private val icons = ItemIcons(context, viewModel)

    // In the dock: the apps its icon there is drawn from, work apps left
    // out while they have their own tab (DrawerController).
    private val shownApps: List<LaunchableApp>? = docked?.let { viewModel.drawerFolderApps(group) }

    override val name: String get() = group.name
    override val icon get() = IconChoice(group.iconPack, group.iconName, group.iconBase64, group.iconRaw)

    // The group's own page has its Hide label.
    override val hideLabel: Boolean? get() = group.hideLabel.takeIf { docked != null }
    override val place: EditPreviewLook.Place? get() = docked?.place
    override val pickerApps: List<LaunchableApp> = viewModel.appsInGroup(group)
    override val style
        get() = EditableFolder.Style(FolderTarget.Group(group.id)) { viewModel.groupFolderLook(group.id) }

    override val swipeToOpen: Boolean
        get() = docked != null && DrawerExtras.of(viewModel.state.value.prefs).dock.opensOnSwipe(docked.key)

    override val swipeIcon: SwipeIcon
        get() = FolderLooks.swipeIcon(viewModel.state.value.prefs, viewModel.groupFolderLook(group.id))

    private fun setSwipeIcon(icon: SwipeIcon): FolderLook =
        FolderLooks.withSwipeIcon(viewModel.state.value.prefs, viewModel.groupFolderLook(group.id), icon)
            .also { viewModel.setGroupFolderLook(group.id, it) }

    override val swipes: EditableFolder.Swipes?
        get() = docked?.let { at ->
            EditableFolder.Swipes(
                at.label, at.target, at.onEdit,
                // Only a folder with an app to tap opens on a swipe.
                EditableFolder.ToOpen(opens = { it && !shownApps.isNullOrEmpty() }, setIcon = ::setSwipeIcon) { on ->
                    viewModel.editDrawerDock { withSwipeOpen(at.key, on) }
                }
            )
        }

    override fun named(typed: String): String = FolderEdits.groupName(group, typed)

    override fun shown(name: String): String = name

    // The group's own or the picked one, or, with Swipe to open folder on
    // and none picked, its first app's unless it shows its preview, as its
    // dock icon is then drawn.
    override fun drawn(icon: IconChoice, swipeToOpen: Boolean, swipeIcon: SwipeIcon): Drawable? {
        val covered = swipeToOpen && swipeIcon == SwipeIcon.FIRST_APP && !icon.isCustom
        val first = shownApps?.firstOrNull()?.takeIf { covered }
        return first?.let(viewModel.appCatalog()::iconFor)?.ownCopy(context.resources)
            ?: icons.drawerFolderIcon(
                group.copy(
                    iconPack = icon.pack, iconName = icon.name, iconBase64 = icon.photo, iconRaw = icon.savedRaw
                ),
                shownApps ?: pickerApps
            )
    }

    override fun save(edit: EditableFolder.Edit) =
        FolderEdits.group(group, edit, withLabel = docked != null).forEach { write ->
            when (write) {
                is FolderWrite.Rename -> viewModel.renameGroup(group, write.name)
                is FolderWrite.Icon -> viewModel.setGroupIcon(
                    group.id,
                    group.copy(
                        iconPack = write.pack, iconName = write.name, iconBase64 = write.photo, iconRaw = write.raw
                    )
                )
                is FolderWrite.HideLabel -> viewModel.setGroupHideLabel(group.id, write.hide)
                is FolderWrite.IconRaw -> Unit
            }
        }
}
