package com.supernova.launcher.ui

import android.view.View
import android.view.ViewGroup

// Nebula: draws DrawerMotion's and DrawerLeaving's pictures: the sheet for
// what slides nothing, and the home screen behind any of them.
// DrawerController keeps the progress and the ends.
// field: the search row. apps: the lists under it.
internal class DrawerMoves(
    private val sheet: ViewGroup,
    private val field: View,
    private val apps: View,
    private val ground: DrawerGround,
    val run: DrawerRun
) {
    private val pose = DrawerPose()
    private val look = DrawerHomeLook()
    private val cut = DrawerCut(sheet)

    // The home screen's views were last moved aside or made smaller.
    private var homeMoved = false

    fun startAt(x: Float, y: Float) = ground.startAt(x, y)

    // For a run to begin from: how everything stands now, whatever moved it
    // there.
    fun here(): DrawerRun {
        val room = ground.measure()
        val out = run.from
        out.x = sheet.translationX
        out.y = sheet.translationY
        out.alpha = sheet.alpha
        out.scale = sheet.scaleX
        out.content = apps.alpha
        out.field = field.alpha
        out.rise = apps.translationY
        if (cut.shown.on) out.window.set(cut.shown) else out.window.whole(room)
        out.home.set(look)
        return run
    }

    fun at(transition: DrawerTransition, p: Float): DrawerPose {
        DrawerMotion.opening(transition, p, ground.measure(), pose)
        return pose
    }

    // How the sheet itself stands at p, but for how far down it is.
    fun place(transition: DrawerTransition, p: Float) {
        at(transition, p)
        drawSheet()
    }

    private fun drawSheet() {
        sheet.translationX = pose.x
        sheet.alpha = pose.alpha
        sheet.scaleX = pose.scale
        sheet.scaleY = pose.scale
    }

    // What is drawn frame by frame at p; the rest has animators of its own.
    fun frame(transition: DrawerTransition, p: Float) {
        if (run.on) {
            run.draw(transition, p, ground.measure(), pose)
            if (!run.held) sheet.translationY = pose.y
        } else {
            if (!transition.cuts) return
            at(transition, p)
        }
        drawSheet()
        cut.show(pose.window)
        if (run.on || transition == DrawerTransition.FROM_DOCK) drawContents()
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
        if (run.on) look.set(pose.home) else DrawerMotion.home(transition, p, room, look)
        if (hold > p) {
            look.alpha = minOf(look.alpha, DrawerOpenCurve.homeAlpha(hold))
            look.y = DrawerMotion.drift(hold, room)
        }
        // Left alone otherwise: the edit mode places the same views by these.
        val moves = look.x != 0f || look.scale != 1f
        for (view in views) {
            view.alpha = look.alpha
            view.translationY = look.y
            if (moves || homeMoved) placeAside(view, room)
        }
        homeMoved = moves
    }

    // Each view is scaled about its own middle, and moved as if about the
    // screen's.
    private fun placeAside(view: View, room: DrawerRoom) {
        val less = 1f - look.scale
        view.scaleX = look.scale
        view.scaleY = look.scale
        view.translationX = look.x + (room.width / 2f - (view.left + view.right) / 2f) * less
        view.translationY = look.y + (room.height / 2f - (view.top + view.bottom) / 2f) * less
    }

    // The closed drawer: nothing is left of the way it came or went.
    fun reset() {
        run.stop()
        ground.forgetStart()
        pose.rest()
        cut.show(pose.window)
        drawContents()
    }
}
