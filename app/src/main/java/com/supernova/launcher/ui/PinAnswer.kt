package com.supernova.launcher.ui

import android.content.pm.LauncherApps.PinItemRequest

// Nebula: what PinRequestActivity does with an app's request to put something
// on the home screen. Either kind is refused while Lock layout is on, before
// anything is asked or bound.
enum class PinAnswer {
    ASK_SHORTCUT,
    ASK_WIDGET,
    LOCKED,
    // Not a request, or one already answered.
    NONE;

    companion object {
        fun to(type: Int?, valid: Boolean, locked: Boolean): PinAnswer = when {
            !valid -> NONE
            type != PinItemRequest.REQUEST_TYPE_SHORTCUT && type != PinItemRequest.REQUEST_TYPE_APPWIDGET -> NONE
            locked -> LOCKED
            type == PinItemRequest.REQUEST_TYPE_SHORTCUT -> ASK_SHORTCUT
            else -> ASK_WIDGET
        }
    }
}
