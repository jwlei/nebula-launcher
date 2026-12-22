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
}
