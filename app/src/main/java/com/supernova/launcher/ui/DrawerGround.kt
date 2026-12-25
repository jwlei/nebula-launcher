package com.supernova.launcher.ui

import android.view.View

// Nebula: what DrawerMotion needs to know of the screen: how large it is,
// where the drawer's circle starts and where the dock is. Read anew at every
// frame, as the phone can be turned in the middle of one.
// corner: the screen's own. plate: whether the dock has a background.
internal class DrawerGround(
    private val sheet: View,
    private val dock: DockBar,
    private val corner: () -> Float,
    private val plate: () -> Boolean
) {

    val room = DrawerRoom().apply { density = sheet.resources.displayMetrics.density }

    // The dock's corners as drawn, kept while it is the same dock: fitting
    // them makes new lists.
    private var radii: FloatArray? = null
    private var radius = 0f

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
        room.side = if (sheet.layoutDirection == View.LAYOUT_DIRECTION_RTL) -1 else 1
        room.corner = corner()
        placeStart()
        placeDock()
        return room
    }

    private fun placeDock() {
        if (!dock.isShown || dock.height == 0 || !plate()) {
            DrawerMotion.strip(room, room.dock)
            radii = null
            return
        }
        val width = dock.width.toFloat()
        val height = dock.height.toFloat()
        val same = radii === dock.corners && room.dock.right - room.dock.left == width &&
            room.dock.bottom - room.dock.top == height
        if (!same) {
            radii = dock.corners
            radius = DockShape.fitted(dock.corners, width, height).max()
        }
        room.dock.set(dock.left.toFloat(), dock.top.toFloat(), dock.right.toFloat(), dock.bottom.toFloat(), radius)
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
