package com.supernova.launcher.ui.settings

import android.view.View
import androidx.activity.ComponentDialog
import androidx.lifecycle.lifecycleScope
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LauncherViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Nebula: the preview a single colour's sheet (ColorSheet) shows: that of
// the page its row is on, following what is saved as colours are picked.
// draft: for an editor that keeps its colour until OK, the prefs the
// picked value would give.
class PagePreview(
    private val kind: PreviewKind,
    private val viewModel: LauncherViewModel,
    private val draft: ((String) -> LauncherPrefs)? = null
) {
    private var frame: PreviewFrame? = null

    fun open(stage: View, dialog: ComponentDialog, value: String) {
        val start = draft?.invoke(value) ?: viewModel.state.value.prefs
        val opened = PreviewFrame(stage, kind, shownFor(start), viewModel).also { frame = it }
        if (draft != null) return
        dialog.lifecycleScope.launch {
            viewModel.state.map { it.prefs }.distinctUntilChanged().drop(1).collect { opened.rebuild(shownFor(it)) }
        }
    }

    fun picked(value: String) {
        draft?.let { frame?.rebuild(shownFor(it(value))) }
    }

    companion object {
        // What is hidden until touched shows, or its colour couldn't be seen.
        internal fun shownFor(prefs: LauncherPrefs): LauncherPrefs = prefs.copy(drawerAlphabetAutoHide = false)
    }
}
