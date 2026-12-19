package com.supernova.launcher.ui

import androidx.core.view.ViewCompat
import com.supernova.launcher.R
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding

// Nebula: a home page's ways to the drawer, search and the feed for a screen
// reader. They open with swipes, which TalkBack's own gestures take first;
// on the page they are actions in TalkBack's menu instead, running what a
// gesture runs. Edit mode holds the page, so they wait it out.
object HomePageActions {

    private val OFFERED = listOf(
        GestureAction.OPEN_DRAWER to R.string.action_open_drawer,
        GestureAction.OPEN_SEARCH to R.string.action_open_search,
        GestureAction.OPEN_FEED to R.string.action_open_feed,
        // Where pages are moved, removed and made the home page with
        // buttons: in edit mode a page is moved by dragging it.
        GestureAction.DESKTOP_PREVIEWS to R.string.action_desktop_previews
    )

    // A page is bound again on every change to it; it takes the actions once.
    fun attach(page: WorkspaceCanvas, actions: ActionRunner) {
        if (page.getTag(R.id.tag_home_page_actions) != null) return
        page.setTag(R.id.tag_home_page_actions, true)
        for ((action, label) in OFFERED) {
            ViewCompat.addAccessibilityAction(page, page.context.getString(label)) { _, _ ->
                !page.itemsInert() && actions.run(GestureBinding(action))
            }
        }
    }
}
