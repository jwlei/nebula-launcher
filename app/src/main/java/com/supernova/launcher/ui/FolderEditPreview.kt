package com.supernova.launcher.ui

import android.graphics.drawable.Drawable
import android.view.View
import android.widget.ImageView
import com.supernova.launcher.R
import com.supernova.launcher.databinding.SheetAppEditBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: a folder's Edit sheet answers as an app's does (AppEditDraft):
// the icon as it will look on the wallpaper, its name under it, chips for
// what differs from when the sheet opened, and Save counting the changes.
// render() after every change; the icon is drawn off the main thread, into
// the preview and the Icon row both.
internal class FolderEditPreview(
    private val binding: SheetAppEditBinding,
    scope: CoroutineScope,
    private val opened: State,
    private val now: () -> State,
    // The name the folder shows for a typed one (an empty one has a stand-in).
    private val shownName: (String) -> String,
    // The folder's icon with the state's choice.
    draw: () -> Drawable?
) {
    // What Save would write: the name, Hide label, and the icon.
    data class State(val name: String, val hidden: Boolean, val icon: FolderEditSheet.IconChoice)

    // How the folder opens, when the sheet's choice differs from the one it
    // opened with: the chip's words (FolderLookRows). Null when unchanged.
    var lookChange: (() -> String?)? = null

    private val icon = IconDrawing(scope, listOf(binding.previewIcon, binding.iconValueImage), draw)

    fun render() {
        val state = now()
        val context = binding.root.context
        binding.previewLabel.text = shownName(state.name)
        // In the dock with its labels off there is none to show (FolderEditSheet.inDock).
        if (binding.previewLabel.visibility != View.GONE) {
            binding.previewLabel.visibility = if (state.hidden) View.INVISIBLE else View.VISIBLE
        }
        val renamed = state.name != opened.name
        val iconChanged = state.icon != opened.icon
        val look = lookChange?.invoke()
        AppEditDraft.showChanges(
            binding.previewChanges,
            buildList {
                if (renamed) add(context.getString(R.string.edit_change_renamed))
                if (state.hidden) add(context.getString(R.string.edit_change_hidden))
                if (state.icon.isCustom) add(context.getString(R.string.edit_change_icon, binding.iconValue.text))
                look?.let(::add)
            }
        )
        val count = listOf(renamed, state.hidden != opened.hidden, iconChanged, look != null).count { it }
        binding.saveButton.text = if (count == 0) {
            context.getString(R.string.save)
        } else {
            context.resources.getQuantityString(R.plurals.save_changes, count, count)
        }
        icon.redraw()
    }

    // A drawing put in its views once done; a newer one cancels it.
    class IconDrawing(
        private val scope: CoroutineScope,
        private val views: List<ImageView>,
        private val draw: () -> Drawable?
    ) {
        private var job: Job? = null

        fun redraw() {
            job?.cancel()
            job = scope.launch {
                // One drawing per view: a drawable has one set of bounds, so
                // two views sharing one would size it for whichever drew last.
                val drawn = withContext(Dispatchers.Default) { views.map { draw() } }
                views.zip(drawn).forEach { (view, picture) ->
                    view.setImageDrawable(picture)
                    view.visibility = if (picture == null) View.GONE else View.VISIBLE
                }
            }
        }
    }
}
