package com.supernova.launcher.ui.settings

import android.widget.TextView
import androidx.core.widget.addTextChangedListener

// Nebula (C1): a title that is never cut. Autosize first: one line, as small
// as its autosize goes; a second line only for a title that still doesn't
// fit, so a long name ("Folders · Work apps") wraps rather than ends in "...".
internal object TitleFit {

    fun watch(view: TextView) {
        view.addTextChangedListener(afterTextChanged = {
            view.maxLines = 1
            view.post { wrapIfCut(view) }
        })
        view.post { wrapIfCut(view) }
    }

    private fun wrapIfCut(view: TextView) {
        val layout = view.layout ?: return
        if (layout.lineCount > 0 && layout.getEllipsisCount(0) > 0) view.maxLines = 2
    }
}
