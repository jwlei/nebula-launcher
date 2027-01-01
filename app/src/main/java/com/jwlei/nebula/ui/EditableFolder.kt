package com.jwlei.nebula.ui

import android.graphics.drawable.Drawable
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.IconGesture
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.ui.FolderEditSheet.IconChoice
import com.jwlei.nebula.ui.settings.FolderTarget

// Nebula: a folder as its Edit sheet sees it, whatever it is kept as: a
// placed one is an item of the home screen (PlacedFolder, a launcher action
// too), a drawer's a group with, in the drawer's dock, an entry there
// (GroupFolder). The sheet asks only this, so a row it gains is one both
// have; what differs between the two is in their two classes and nowhere
// else. A part a folder has none of here is null, and its rows stay away.
internal interface EditableFolder {
    val name: String

    // Its icon as it stands, the sheet's own to change until Save.
    val icon: IconChoice

    // Hide label; null where the sheet has no such row.
    val hideLabel: Boolean?

    // Tile background; null where the sheet has no such row.
    val tile: TileBackgroundRow? get() = null

    // Where its preview shows it; null for none, the Icon row then shows
    // the icon and the sheet has its title.
    val place: EditPreviewLook.Place?

    // Its apps, whose icons lead the icon picker.
    val pickerApps: List<LaunchableApp>

    // Its own page of the Folders settings.
    val style: Style?

    // Swipe to open folder as it is stored, for the icon it is drawn with.
    val swipeToOpen: Boolean

    // Its swipes and double tap; null where it has none.
    val swipes: Swipes?

    // The name it will have for one typed, and the one it shows for that.
    fun named(typed: String): String

    fun shown(name: String): String

    // Its icon with the sheet's choices, look among them (what it shows with
    // Swipe to open folder on, how its apps are arranged). Off the main thread.
    fun drawn(icon: IconChoice, swipeToOpen: Boolean, look: FolderLook): Drawable?

    fun save(edit: Edit)

    class Edit(val name: String, val hideLabel: Boolean, val icon: IconChoice)

    // look is read live; set stores another at once.
    class Style(val target: FolderTarget, val look: () -> FolderLook, val set: (FolderLook) -> Unit)

    // The gesture rows: what each is called and runs, read live, and the
    // host's picker for one, which commits it at once.
    class Swipes(
        val label: (IconGesture) -> String?,
        val target: (IconGesture) -> String?,
        val onEdit: (IconGesture, onPicked: (String?, String?) -> Unit) -> Unit,
        // Swipe to open folder; null for none (a launcher action).
        val toOpen: ToOpen?,
        // The lock they wait for; null for none.
        val lock: SheetLock? = null
    )

    class ToOpen(
        // Whether the swipe up is then the folder's own: not while it has
        // nothing a tap would open.
        val opens: (on: Boolean) -> Boolean,
        val set: (on: Boolean) -> Unit
    )
}

// What Save writes, for each kind: only what differs from how it was.
internal sealed interface FolderWrite {
    data class Rename(val name: String) : FolderWrite
    data class HideLabel(val hide: Boolean) : FolderWrite
    data class Icon(val pack: String?, val name: String?, val photo: String?, val raw: Boolean) : FolderWrite
    data class IconRaw(val raw: Boolean) : FolderWrite
}

internal object FolderEdits {

    // A folder's name may be cleared; a launcher action keeps the one it has.
    fun placedName(item: LauncherItem, typed: String): String =
        if (item.itemType == ItemType.FOLDER) typed else typed.ifEmpty { item.label }

    fun placed(item: LauncherItem, edit: EditableFolder.Edit): List<FolderWrite> {
        val isFolder = item.itemType == ItemType.FOLDER
        val icon = edit.icon
        val picked = icon.pack != item.customIconPack || icon.name != item.customIconName ||
            icon.photo != item.iconBase64
        return listOfNotNull(
            FolderWrite.Rename(edit.name).takeIf { edit.name != item.label },
            FolderWrite.HideLabel(edit.hideLabel).takeIf { isFolder && edit.hideLabel != item.hideLabel },
            // A photo stands alone, a pack icon (or the default) replaces it.
            FolderWrite.Icon(
                icon.pack.takeIf { icon.photo == null }, icon.name.takeIf { icon.photo == null }, icon.photo,
                icon.savedRaw
            ).takeIf { picked },
            FolderWrite.IconRaw(icon.savedRaw).takeIf { icon.savedRaw != item.iconRaw }
        )
    }

    // A group keeps its name while the field is empty.
    fun groupName(group: DrawerGroup, typed: String): String = typed.ifEmpty { group.name }

    // withLabel: whether the sheet had Hide label (not from the group's own
    // page, which has it).
    fun group(group: DrawerGroup, edit: EditableFolder.Edit, withLabel: Boolean): List<FolderWrite> {
        val icon = edit.icon
        val was = IconChoice(group.iconPack, group.iconName, group.iconBase64, group.iconRaw)
        return listOfNotNull(
            FolderWrite.Rename(edit.name).takeIf { edit.name != group.name },
            FolderWrite.Icon(icon.pack, icon.name, icon.photo, icon.savedRaw)
                .takeIf { icon.copy(raw = icon.savedRaw) != was },
            FolderWrite.HideLabel(edit.hideLabel).takeIf { withLabel && edit.hideLabel != group.hideLabel }
        )
    }
}
