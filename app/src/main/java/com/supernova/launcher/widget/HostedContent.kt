package com.supernova.launcher.widget

import android.view.View

// Nebula: what a widget's view holds when Nebula draws the widget itself, in
// place of what its provider would send (RemoteViews): an open folder
// (FolderWidgetView). SupernovaWidgetHostView asks for it once and keeps it.
interface HostedContent {
    val view: View

    // The colour its words are in: the text colour of the widget's look
    // (WidgetLooks), told each time the look is put on.
    fun wear(text: Int)

    // Whether the press under way is on something with a hold of its own, an
    // icon with its menu: the widget's menu then stays away.
    val holdsPress: Boolean

    // What doesn't fit is a page away sideways, not a scroll up and down: in
    // a stack that turns on swipes up and down, which keeps those.
    var sideways: Boolean

    // Whether a sideways swipe that way (dx < 0: left) brings more of it.
    fun turns(dx: Float): Boolean
}
