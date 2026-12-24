package com.supernova.launcher.ui

import android.app.Activity
import com.supernova.launcher.R
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.imports.ImportOffer
import com.supernova.launcher.data.imports.ImportPick

// Nebula: asks what of another launcher's backup to bring over, before the
// import says what that changes. Everything starts ticked.
internal class ImportChecklist(private val activity: Activity, private val offer: ImportOffer) {

    private enum class Part { HOME, TABS, NAMES, HIDDEN, FOLDER }

    private class Row(val part: Part, val label: String, val folder: Long? = null)

    private val rows = buildList {
        if (offer.home) add(Row(Part.HOME, activity.getString(R.string.import_pick_home)))
        if (offer.tabs > 0) add(Row(Part.TABS, activity.getString(R.string.import_pick_tabs, offer.tabs)))
        if (offer.names > 0) add(Row(Part.NAMES, activity.getString(R.string.import_pick_names, offer.names)))
        if (offer.hidden > 0) add(Row(Part.HIDDEN, activity.getString(R.string.import_pick_hidden, offer.hidden)))
        offer.folders.forEach { folder ->
            val label = activity.getString(R.string.import_pick_folder, folder.title, folder.apps)
            add(Row(Part.FOLDER, label, folder.id))
        }
    }

    // A list of ticks as the app's others are (PickSheet). Nothing ticked is
    // nothing to go on with.
    fun show(onPicked: (ImportPick) -> Unit) {
        val look = PickerLook.of(activity, activity.appGraph.preferences.latest ?: LauncherPrefs())
        PickSheet(look, activity.getString(R.string.import_pick_title), rows.map { it.label })
            .many(BooleanArray(rows.size) { true }, confirm = R.string.next, needsOne = true) { ticked ->
                onPicked(pick(ticked))
            }
    }

    private fun pick(ticked: BooleanArray): ImportPick {
        val chosen = rows.filterIndexed { index, _ -> ticked[index] }
        fun has(part: Part) = chosen.any { it.part == part }
        return ImportPick(
            home = has(Part.HOME),
            tabs = has(Part.TABS),
            names = has(Part.NAMES),
            folders = chosen.mapNotNull { it.folder }.toSet(),
            hidden = has(Part.HIDDEN)
        )
    }
}
