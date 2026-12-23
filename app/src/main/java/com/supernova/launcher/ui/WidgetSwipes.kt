package com.supernova.launcher.ui

import com.supernova.launcher.modes.HomePieces

// Nebula: which swipes a press on a widget keeps from the home screen's
// gestures and the drawer pull. A widget whose content scrolls up and down
// keeps those two alone: a swipe left or right over it turns the page, or
// runs its gesture where there is no page that way, as on empty space.
// Content that moves sideways itself says so once it does
// (SupernovaWidgetHostView.contentOwnsTouch).
internal object WidgetSwipes {

    // stack: what the stack the widget is in keeps, along its own axis.
    fun kept(scrolls: Boolean, stack: HomePieces.Claims): HomePieces.Claims =
        HomePieces.Claims(up = scrolls || stack.up, down = scrolls || stack.down, sideways = stack.sideways)
}
