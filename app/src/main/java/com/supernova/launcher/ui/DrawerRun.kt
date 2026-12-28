package com.supernova.launcher.ui

import android.animation.ValueAnimator

// Nebula: the drawer going its own way (DrawerClosing), or caught at it: from
// the picture it had when that began to where it is heading. DrawerMoves
// draws it.
// redraw: draws the controller's progress again, for the one part that moves
// on its own time.
internal class DrawerRun(private val redraw: () -> Unit) {
    private enum class Kind { NONE, LEAVING, BACK, CAUGHT }

    // Set before a run begins (DrawerMoves.here).
    val from = DrawerPose()

    private var kind = Kind.NONE
    private var closing = DrawerClosing.SAME
    private var fromProgress = 0f

    // Where it would be with no run on.
    private val under = DrawerPose()

    // How far a finger's catch has come.
    private var caught = 0f
    private var catching: ValueAnimator? = null

    val on: Boolean get() = kind != Kind.NONE
    val leaving: Boolean get() = kind == Kind.LEAVING

    // A finger has the sheet, or the animator that took over from it.
    val held: Boolean get() = kind == Kind.CAUGHT

    fun leave(closing: DrawerClosing, progress: Float) {
        begin(Kind.LEAVING, progress)
        this.closing = closing
    }

    // An open during it: the drawer comes back from where it had got to.
    fun back(progress: Float) = begin(Kind.BACK, progress)

    // A pull during it: the finger has the sheet at once, and what else the
    // closing had changed goes over ms.
    fun catch(ms: Long) {
        begin(Kind.CAUGHT, 0f)
        catching = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ms
            interpolator = Motion.OUT
            addUpdateListener {
                caught = it.animatedValue as Float
                redraw()
            }
            start()
        }
    }

    private fun begin(next: Kind, progress: Float) {
        stop()
        kind = next
        fromProgress = progress
    }

    fun stop() {
        catching?.cancel()
        caught = 0f
        kind = Kind.NONE
    }

    // The picture at progress p.
    fun draw(transition: DrawerTransition, p: Float, room: DrawerRoom, out: DrawerPose) {
        if (kind == Kind.LEAVING) {
            DrawerLeaving.at(closing, from, share(fromProgress - p, fromProgress), room, out)
            return
        }
        val at = if (held) caught else share(p - fromProgress, 1f - fromProgress)
        DrawerMotion.opening(transition, if (held) p else 1f, room, under)
        DrawerLeaving.back(from, under, at, room, out)
    }

    // Asked once a frame is drawn: whether that was a run's last.
    fun over(p: Float): Boolean = (kind == Kind.BACK && p >= 1f) || (held && caught >= 1f)

    private fun share(part: Float, whole: Float): Float = if (whole <= 0f) 1f else (part / whole).coerceIn(0f, 1f)
}
