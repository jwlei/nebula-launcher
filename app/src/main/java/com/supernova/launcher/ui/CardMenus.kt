package com.supernova.launcher.ui

import android.graphics.PointF
import android.view.View

// Nebula: the cards' menus (FeedCardRoutes): opened as the launcher opens
// its item menus (their style, room and shadow; Back and a tap outside close
// it), and the one up kept, for a drag that picks its card up to take it
// away (FeedCardOrder).
//
// open: shows a menu at the press's x in window coordinates, or else at the
// anchor, with the rows `rows` puts in it.
class CardMenus(
    private val open: (anchor: View, touchX: Float?, rows: (SupernovaPopupMenu) -> Unit) -> SupernovaPopupMenu
) {

    private var shown: SupernovaPopupMenu? = null

    fun show(anchor: View, at: PointF?, rows: (SupernovaPopupMenu) -> Unit) {
        shown = open(anchor, at?.x, rows)
    }

    fun dismiss() {
        shown?.takeIf { it.isShowing }?.dismiss()
        shown = null
    }
}
