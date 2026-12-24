package com.supernova.launcher.data.imports

// Nebula: what of another launcher's backup to bring over, as ticked in the
// checklist an import opens with (ui/ImportChecklist).
internal data class ImportPick(
    // The home screen and dock, with the grids sized to hold them.
    val home: Boolean,
    // The drawer's tabs, each with the apps it holds.
    val tabs: Boolean,
    // The names apps were given there.
    val names: Boolean,
    // The drawer folders, by their id in the backup (ForeignGroup.id).
    val folders: Set<Long>,
    // The apps it hid, hidden here too.
    val hidden: Boolean = false
)

// A backup's layout and what to take of it.
internal class PickedLayout(val layout: ForeignLayout, val pick: ImportPick)

// What a backup has to offer, only what this phone can use: a folder counts
// the apps installed here, and one left with none isn't offered.
internal class ImportOffer(
    val home: Boolean,
    val tabs: Int,
    val names: Int,
    val folders: List<Folder>,
    val hidden: Int = 0
) {

    val isEmpty: Boolean get() = !home && tabs == 0 && names == 0 && hidden == 0 && folders.isEmpty()

    class Folder(val id: Long, val title: String, val apps: Int)

    companion object {
        fun of(layout: ForeignLayout, phone: LayoutConverter.Phone): ImportOffer {
            val groups = layout.groups.orEmpty()
            return ImportOffer(
                home = layout.items.isNotEmpty(),
                tabs = groups.count { !it.folder },
                names = ImportedAppNames.keyed(layout.names, phone).size,
                folders = groups.filter { it.folder }.map { folder ->
                    val apps = folder.apps.mapNotNull { DrawerGroupConverter.key(it, phone) }.distinct().size
                    Folder(folder.id, folder.title.ifBlank { phone.groupNames.folder }, apps + folder.folders.size)
                }.filter { it.apps > 0 },
                hidden = ImportedHiddenApps.keyed(layout.hidden, phone).size
            )
        }
    }
}
