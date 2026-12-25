package com.supernova.launcher.ui

import android.view.View
import android.view.ViewGroup

// Nebula: draws DrawerMotion's pictures: the sheet for the openings that
// slide nothing, and the home screen behind any of them. DrawerController
// keeps the progress and the ends.
internal class DrawerMoves(private val sheet: ViewGroup, dock: View) {

    private val ground = DrawerGround(sheet, dock)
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
        sheet.alpha = at.alpha
        sheet.scaleX = at.scale
        sheet.scaleY = at.scale
    }

    fun frame(transition: DrawerTransition, p: Float) {
        if (!transition.cuts) return
        place(transition, p)
        cut.show(pose.window)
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
            view.translationY = look.y
        }
    }

    // The closed drawer: nothing is left of the way it came or went.
    fun reset() {
        ground.forgetStart()
        pose.rest()
        cut.show(pose.window)
    }
}
