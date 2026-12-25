package com.supernova.launcher.ui

import android.view.View
import android.view.ViewGroup

// Nebula: draws DrawerMotion's pictures: the sheet for the openings that
// slide nothing, and the home screen behind any of them. DrawerController
// keeps the progress and the ends.
// field: the search row. apps: the lists under it.
internal class DrawerMoves(
    private val sheet: ViewGroup,
    private val field: View,
    private val apps: View,
    private val ground: DrawerGround
) {
    private val pose = DrawerPose()
    private val look = DrawerHomeLook()
    private val cut = DrawerCut(sheet)

    fun startAt(x: Float, y: Float) = ground.startAt(x, y)

    fun at(transition: DrawerTransition, p: Float): DrawerPose {
        DrawerMotion.opening(transition, p, ground.measure(), pose)
        return pose
    }

    // How the sheet itself stands at p, but for how far down it is.
    fun place(transition: DrawerTransition, p: Float) {
        val at = at(transition, p)
        sheet.translationX = at.x
        sheet.alpha = at.alpha
        sheet.scaleX = at.scale
        sheet.scaleY = at.scale
    }

    fun frame(transition: DrawerTransition, p: Float) {
        if (!transition.cuts) return
        place(transition, p)
        cut.show(pose.window)
        if (transition == DrawerTransition.FROM_DOCK) drawContents()
    }

    private fun drawContents() {
        for (index in 0 until sheet.childCount) {
            val child = sheet.getChildAt(index)
            child.alpha = if (child === field) pose.field else pose.content
        }
        apps.translationY = pose.rise
    }

    // hold: the search window's own hold on the home screen
    // (DrawerController.holdHomeForSearch), which fades it as Slide up does.
    fun drawHome(views: List<View>, transition: DrawerTransition, p: Float, hold: Float) {
        val room = ground.measure()
        DrawerMotion.home(transition, p, room, look)
        if (hold > p) {
            look.alpha = minOf(look.alpha, DrawerOpenCurve.homeAlpha(hold))
            look.y = DrawerMotion.drift(hold, room)
        }
        for (view in views) {
            view.alpha = look.alpha
            view.translationX = look.x
            view.translationY = look.y
        }
    }

    // The closed drawer: nothing is left of the way it came or went.
    fun reset() {
        ground.forgetStart()
        pose.rest()
        cut.show(pose.window)
        drawContents()
    }
}
