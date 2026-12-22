package com.supernova.launcher.ui

import android.view.View
import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: the List and Index home screens open a letter's apps or a folder's
// in their own place, where the grid has a page or a card for them. A screen
// reader hears it as it does there (#605, #650): "Games folder opened" and
// "Folder closed", and "Apps under B" as a letter's apps come in. A pane
// title, not an announcement, except for a folder closed, as there: the
// reading that lands on what came in cuts an announcement off.
//
// rest: what the pane shows with nothing open, said on the way back from a
// letter.
class PlaceSpeech(private val pane: View, @param:StringRes private val rest: Int) {

    // What is open; nothing at rest. folder: its name, blank for one with none.
    data class Place(val letter: String? = null, val folder: String? = null)

    enum class Change { SAME, LETTER, FOLDER, FOLDER_CLOSED, BACK, QUIET }

    private var place = Place()

    // True when it is said. aloud: as the user went there; false for a
    // cleanup (the launcher left for an app), which the grid keeps to itself.
    fun at(now: Place, aloud: Boolean = true): Boolean {
        val change = change(place, now, aloud)
        place = now
        val context = pane.context
        when (change) {
            Change.SAME -> Unit
            Change.LETTER -> PaneTitles.name(pane, context.getString(R.string.a11y_letter_apps, now.letter))
            Change.FOLDER -> PaneTitles.name(pane, context.folderOpenedPaneTitle(now.folder.orEmpty(), pages = 1))
            Change.FOLDER_CLOSED -> {
                pane.announceForAccessibility(context.getString(R.string.folder_closed))
                pane.accessibilityPaneTitle = null
            }
            Change.BACK -> PaneTitles.name(pane, context.getString(rest))
            Change.QUIET -> pane.accessibilityPaneTitle = null
        }
        return change != Change.SAME && change != Change.QUIET
    }

    companion object {
        fun change(before: Place, now: Place, aloud: Boolean): Change = when {
            now == Place() && !aloud -> Change.QUIET
            now == before -> Change.SAME
            now.letter != null -> Change.LETTER
            now.folder != null -> Change.FOLDER
            before.folder != null -> Change.FOLDER_CLOSED
            else -> Change.BACK
        }
    }
}
