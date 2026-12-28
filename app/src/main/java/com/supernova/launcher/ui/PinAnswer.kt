package com.supernova.launcher.ui

import android.content.pm.LauncherApps.PinItemRequest

// Nebula: what PinRequestActivity does with an app's request to put something
// on the home screen. A widget is refused while Lock layout is on, before
// anything is asked or bound; a shortcut can go in the drawer's list then,
// unless Lock app drawer is on too.
enum class PinAnswer {
    ASK_SHORTCUT,
    ASK_WIDGET,
    LOCKED,
    // Not a request, or one already answered.
    NONE;

    companion object {
        fun to(type: Int?, valid: Boolean, locked: Boolean, drawerLocked: Boolean): PinAnswer = when {
            !valid -> NONE
            type != PinItemRequest.REQUEST_TYPE_SHORTCUT && type != PinItemRequest.REQUEST_TYPE_APPWIDGET -> NONE
            type == PinItemRequest.REQUEST_TYPE_SHORTCUT -> if (locked && drawerLocked) LOCKED else ASK_SHORTCUT
            else -> if (locked) LOCKED else ASK_WIDGET
        }
    }
}
