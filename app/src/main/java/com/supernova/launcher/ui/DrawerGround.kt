package com.supernova.launcher.ui

import android.view.View

// Nebula: what DrawerMotion needs to know of the screen: how large it is, and
// where the drawer's circle starts. Read anew at every frame, as the phone
// can be turned in the middle of one.
internal class DrawerGround(private val sheet: View, private val dock: View) {

    val room = DrawerRoom()

    // Where the swipe that opened the drawer began, and how wide the screen
    // was: it means nothing once the phone is turned.
    private var startX = 0f
    private var startY = 0f
    private var startWidth = NOWHERE

    fun startAt(x: Float, y: Float) {
        startX = x
        startY = y
        startWidth = measure().width
    }

    fun forgetStart() {
        startWidth = NOWHERE
    }

    fun measure(): DrawerRoom {
        // The sheet's own size, or its parent's before its first layout.
        val from = if (sheet.width > 0 && sheet.height > 0) sheet else sheet.parent as? View
        room.width = (from?.width ?: 0).toFloat()
        room.height = (from?.height ?: 0).coerceAtLeast(1).toFloat()
        placeStart()
        return room
    }

    // Opened some other way than by a swipe: the middle of the dock.
    private fun placeStart() {
        val docked = dock.isShown && dock.height > 0
        room.startX = when {
            startWidth == room.width -> startX
            docked -> dock.left + dock.width / 2f
            else -> room.width / 2f
        }
        room.startY = when {
            startWidth == room.width -> startY
            docked -> dock.top + dock.height / 2f
            else -> room.height
        }
    }

    private companion object {
        const val NOWHERE = -1f
    }
}
