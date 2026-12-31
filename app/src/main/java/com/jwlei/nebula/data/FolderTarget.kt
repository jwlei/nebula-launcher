package com.jwlei.nebula.data

import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.modes.LauncherModes

// Nebula: the folder that Choose a folder to open was given: one on the home
// screen by its item's id, or one in the drawer by its group's. Stored as
// "home:<id>" or "drawer:<id>" in the action's payload. A group's id can be
// any text (its name, for one from before ids), so only the first ':' counts.
data class FolderTarget(val inDrawer: Boolean, val id: String) {

    fun encode(): String = (if (inDrawer) DRAWER else HOME) + id

    fun drawerFolder(groups: List<DrawerGroup>): DrawerGroup? = groups.firstOrNull { inDrawer && it.id == id }

    // On the home screen that shows. Another launcher style or screen (the
    // phone sideways, unfolded) has folders of its own: there it is the one
    // with the name of the folder that was picked.
    fun homeFolder(model: LauncherModel): LauncherItem? {
        if (inDrawer) return null
        val here = model.items.filter { it.itemType == ItemType.FOLDER }
        return here.firstOrNull { it.id == id } ?: pickedName(model)?.let { name ->
            here.firstOrNull { it.label == name }
        }
    }

    private fun pickedName(model: LauncherModel): String? = LauncherModes.itemsOf(model)
        .firstOrNull { it.id == id && it.itemType == ItemType.FOLDER }?.label?.takeIf { it.isNotBlank() }

    companion object {
        private const val HOME = "home:"
        private const val DRAWER = "drawer:"

        fun decode(payload: String?): FolderTarget? = when {
            payload == null -> null
            payload.startsWith(HOME) -> FolderTarget(false, payload.removePrefix(HOME))
            payload.startsWith(DRAWER) -> FolderTarget(true, payload.removePrefix(DRAWER))
            else -> null
        }?.takeIf { it.id.isNotEmpty() }
    }
}

// Nebula: a renamed folder's new name in what opens it. from and to: what the
// picker calls the action for the old name and the new ("Open Games"). One
// its user named keeps that name.
internal class FolderRename(
    target: FolderTarget,
    private val from: String,
    private val to: String
) : BoundTargets() {

    private val payload = target.encode()

    override fun followed(holder: String, bound: GestureBinding): GestureBinding {
        val opensIt = bound.action == GestureAction.OPEN_CHOSEN_FOLDER && bound.payload == payload
        return if (opensIt && bound.label == from) bound.copy(label = to) else bound
    }

    // A folder is the same one whichever style runs the gesture.
    fun everywhere(prefs: LauncherPrefs): LauncherPrefs =
        LauncherMode.entries.fold(prefs) { now, mode -> settings(now, mode) }
}
