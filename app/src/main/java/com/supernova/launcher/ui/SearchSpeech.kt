package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.R

// Nebula: how many results a search found, said once they are in. The list
// under the field changed with every letter and a screen reader said only
// the letter, so whether anything matched, or nothing did, went unheard.
internal class SearchSpeech {

    private var said: String? = null

    // Said when the count changes, not on every letter that leaves it as it was.
    fun found(list: View, count: Int) {
        val text = if (count > 0) {
            list.resources.getQuantityString(R.plurals.a11y_search_results, count, count)
        } else {
            list.context.getString(R.string.search_no_matches)
        }
        if (text == said) return
        said = text
        list.announceForAccessibility(text)
    }

    // An emptied field: the next search is said afresh.
    fun clear() {
        said = null
    }
}
