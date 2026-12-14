package com.supernova.launcher.ui

import android.app.Activity
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.imports.ImportOffer
import com.supernova.launcher.data.imports.ImportPick

// Nebula: asks what of another launcher's backup to bring over, before the
// import says what that changes. Everything starts ticked.
internal class ImportChecklist(private val activity: Activity, private val offer: ImportOffer) {

    private enum class Part { HOME, TABS, NAMES, FOLDER }

    private class Row(val part: Part, val label: String, val folder: Long? = null)

    private val rows = buildList {
        if (offer.home) add(Row(Part.HOME, activity.getString(R.string.import_pick_home)))
        if (offer.tabs > 0) add(Row(Part.TABS, activity.getString(R.string.import_pick_tabs, offer.tabs)))
        if (offer.names > 0) add(Row(Part.NAMES, activity.getString(R.string.import_pick_names, offer.names)))
        offer.folders.forEach { folder ->
            val label = activity.getString(R.string.import_pick_folder, folder.title, folder.apps)
            add(Row(Part.FOLDER, label, folder.id))
        }
    }

    private val ticked = BooleanArray(rows.size) { true }

    fun show(onPicked: (ImportPick) -> Unit) {
        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.import_pick_title)
            .setMultiChoiceItems(rows.map { it.label }.toTypedArray(), ticked) { dialog, which, checked ->
                ticked[which] = checked
                // Nothing ticked is nothing to go on with.
                (dialog as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = ticked.any { it }
            }
            .setPositiveButton(R.string.next) { _, _ -> onPicked(pick()) }
            .setNegativeButton(R.string.cancel, null)
            .show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = ticked.any { it }
    }

    private fun pick(): ImportPick {
        val chosen = rows.filterIndexed { index, _ -> ticked[index] }
        fun has(part: Part) = chosen.any { it.part == part }
        return ImportPick(has(Part.HOME), has(Part.TABS), has(Part.NAMES), chosen.mapNotNull { it.folder }.toSet())
    }
}
