package com.supernova.launcher.data

import com.supernova.launcher.data.AppItemEdits.hasIcon
import com.supernova.launcher.data.AppItemEdits.withoutIcon

// Nebula: Icons by place: one icon pack put on the apps on the home screen, in
// the dock or in folders, or any of those, whatever pack the launcher wears.
// Each app gets the icon as one picked in its own Edit (LauncherItem.appEdit),
// so the drawer and the applied pack are left alone.
object PlacedIcons {

    // FOLDERS: the apps in folders, on a home page and in the dock.
    enum class Place { HOME, DOCK, FOLDERS }

    fun placeOf(item: LauncherItem): Place = when (item.container) {
        ContainerType.WORKSPACE -> Place.HOME
        ContainerType.DOCK -> Place.DOCK
        ContainerType.FOLDER -> Place.FOLDERS
    }

    fun apps(model: LauncherModel, places: Set<Place>): List<LauncherItem> =
        model.items.filter { it.isAppIn(places) }

    // Those with an icon of their own, which Reset takes off.
    fun changed(model: LauncherModel, places: Set<Place>): Int =
        apps(model, places).count { it.appEdit?.hasIcon() == true }

    // The pack's icon for each of the apps it has one for, in their order; two
    // apps can share one.
    fun covered(apps: List<LauncherItem>, names: Map<String, String>): List<String> =
        apps.mapNotNull { app -> AppItemEdits.appKey(app)?.let(names::get) }

    // names: the pack's icon for an app, by AppItemEdits.appKey. An app the
    // pack has none for keeps the icon it has. As picked in Edit: a shape or
    // style picked before stays, and a photo goes.
    fun applied(model: LauncherModel, places: Set<Place>, pack: String, names: Map<String, String>): LauncherModel =
        edited(model, places) { item ->
            val key = AppItemEdits.appKey(item)
            val name = names[key] ?: return@edited item.appEdit
            val shown = AppItemEdits.effective(item, model.appOverrides) ?: AppOverride()
            val edit = shown.copy(iconPackPackage = pack, iconDrawableName = name, iconBase64 = null)
            AppItemEdits.stored(edit, model.appOverrides[key])
        }

    // Back to what the drawer draws; names and hidden labels stay.
    fun reset(model: LauncherModel, places: Set<Place>): LauncherModel =
        edited(model, places) { item -> item.appEdit?.withoutIcon()?.takeUnless(AppOverride::isEmpty) }

    // The edits a change replaced, by item, for Undo.
    fun replaced(before: LauncherModel, after: LauncherModel): Map<String, AppOverride?> {
        val now = after.items.associateBy { it.id }
        return before.items.filter { now[it.id]?.appEdit != it.appEdit }.associate { it.id to it.appEdit }
    }

    fun restored(model: LauncherModel, edits: Map<String, AppOverride?>): LauncherModel =
        model.copy(items = model.items.map { if (it.id in edits) it.copy(appEdit = edits[it.id]) else it })

    private fun edited(
        model: LauncherModel,
        places: Set<Place>,
        edit: (LauncherItem) -> AppOverride?
    ): LauncherModel = model.copy(
        items = model.items.map { if (it.isAppIn(places)) it.copy(appEdit = edit(it)) else it }
    )

    private fun LauncherItem.isAppIn(places: Set<Place>): Boolean =
        itemType == ItemType.APP && placeOf(this) in places
}
