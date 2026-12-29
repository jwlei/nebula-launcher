package com.jwlei.nebula.ui.settings

import android.view.View
import androidx.activity.ComponentDialog
import androidx.lifecycle.lifecycleScope
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.settings.preview.ShownFolder
import com.jwlei.nebula.ui.settings.preview.ShownWidget
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Nebula: the preview a single colour's sheet (ColorSheet) shows: that of
// the page its row is on, following what is saved as colours are picked.
// draft: for an editor that keeps its colour until OK, the prefs the
// picked value would give. item: on one folder's or widget's page, that
// one, as the page's own preview draws it.
class PagePreview(
    private val kind: PreviewKind,
    private val viewModel: LauncherViewModel,
    private val item: Item? = null,
    private val draft: ((String) -> LauncherPrefs)? = null
) {
    // What an item's page (ItemPage) hands its preview: the prefs it draws
    // with, and the widget or folder in place of the sample.
    class Item(
        val shown: (LauncherPrefs) -> LauncherPrefs,
        val widget: ShownWidget?,
        val folder: () -> ShownFolder?
    )

    private var frame: PreviewFrame? = null

    fun open(stage: View, dialog: ComponentDialog, value: String) {
        val start = draft?.invoke(value) ?: viewModel.state.value.prefs
        val opened = PreviewFrame(stage, kind, shownFor(start), viewModel) { view ->
            view.widget = item?.widget
            view.folder = item?.folder?.invoke()
        }.also { frame = it }
        if (draft != null) return
        dialog.lifecycleScope.launch {
            viewModel.state.map { it.prefs }.distinctUntilChanged().drop(1).collect { opened.rebuild(shownFor(it)) }
        }
    }

    // A draft's colour is shown from the value; an item's may be kept
    // outside the prefs (a widget's look), which no saved prefs would show.
    fun picked(value: String) {
        val prefs = draft?.invoke(value) ?: viewModel.state.value.prefs.takeIf { item != null } ?: return
        frame?.rebuild(shownFor(prefs))
    }

    // What is hidden until touched shows, or its colour couldn't be seen.
    private fun shownFor(prefs: LauncherPrefs): LauncherPrefs =
        (item?.shown?.invoke(prefs) ?: prefs).withDrawer { copy(drawerAlphabetAutoHide = false) }
}
