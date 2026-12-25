package com.supernova.launcher.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.graphics.PointF
import android.transition.TransitionValues
import android.transition.Visibility
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import androidx.core.view.doOnPreDraw
import com.supernova.launcher.R

// How a popup window leaves: its exit transition, playing [animator].
// PopupWindow counts as closed as soon as it is dismissed, whatever closed
// it - its listener has run, and its window takes no more touches or keys -
// so only the picture is left on screen until the animation ends. It runs on
// the main thread: where something slow to build follows, skip it
// (dismiss, below).
//
// The animator starts from where the views are, which may be half way
// through opening, or hidden under a drag that left the window.
class PopupExit(
    // A view in the window under the popup's. That window going away (a
    // recreate) ends the animation, or the popup's would
    // leak. Its content is what is watched: a recreate keeps the rest.
    below: View,
    private val animator: () -> Animator
) : Visibility() {

    private val host: View = below.rootView.let { it.findViewById(android.R.id.content) ?: it }

    init {
        mode = MODE_OUT
    }

    override fun onDisappear(
        sceneRoot: ViewGroup,
        view: View,
        startValues: TransitionValues?,
        endValues: TransitionValues?
    ): Animator = animator().also(::endWithHost)

    private fun endWithHost(animator: Animator) {
        val gone = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) = animator.end()
        }
        host.addOnAttachStateChangeListener(gone)
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) = host.removeOnAttachStateChangeListener(gone)
        })
    }
}

// A menu grows out of the point it was opened from and goes back into it.
//
// It grows in its own views, and leaves as a window animation, which the
// system runs: a row's action often builds a whole sheet or screen, and an
// exit on this thread (PopupExit) kept the menu up, untouched, until that
// was done. A window animation can't be given a point, so it goes to the
// corner nearest it, which at this scale is a few pixels off.
// Nebula: the long-press menu can open in other ways (MenuAnimation).
object MenuMotion {

    // show: puts the window up. Its size is set by then. pivotX and pivotY:
    // the point, in the menu's content. speed: Animations.factor; 0 and the
    // menu is just there, and just gone.
    fun show(popup: PopupWindow, pivotX: Float, pivotY: Float, speed: Float, show: () -> Unit) =
        show(popup, MenuOpening(PointF(pivotX, pivotY), speed), show)

    internal fun show(popup: PopupWindow, opening: MenuOpening, show: () -> Unit) {
        val animate = opening.speed > 0f
        // 0, not the -1 default, keeps the system's own popup animation out.
        popup.animationStyle = if (animate) {
            exitStyle(opening.at.x < popup.width / 2f, opening.at.y < popup.height / 2f, fast = opening.speed < 1f)
        } else {
            0
        }
        show()
        if (!animate) return
        play(popup.contentView, opening)
    }

    // The opening on the menu's view, which may not be in its window yet.
    internal fun play(menu: View, opening: MenuOpening) {
        val look = opening.look
        // With its first frame: a new window takes a few to come up, and
        // started with it, most of the growth was over before it showed.
        menu.doOnPreDraw {
            menu.pivotX = opening.at.x
            menu.pivotY = opening.at.y
            menu.alpha = 0f
            menu.scaleX = look.from
            menu.scaleY = look.from
            menu.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration((look.openMs * opening.speed).toLong())
                .setInterpolator(look::arrived)
                .start()
            opening.inside()
        }
    }

    // fast: the Fast animation speed, whose close has styles of its own
    // (a window animation's length is the style's, not the code's).
    private fun exitStyle(left: Boolean, top: Boolean, fast: Boolean): Int = if (fast) {
        when {
            top && left -> R.style.Animation_Supernova_Menu_TopLeft_Fast
            top -> R.style.Animation_Supernova_Menu_TopRight_Fast
            left -> R.style.Animation_Supernova_Menu_BottomLeft_Fast
            else -> R.style.Animation_Supernova_Menu_BottomRight_Fast
        }
    } else {
        when {
            top && left -> R.style.Animation_Supernova_Menu_TopLeft
            top -> R.style.Animation_Supernova_Menu_TopRight
            left -> R.style.Animation_Supernova_Menu_BottomLeft
            else -> R.style.Animation_Supernova_Menu_BottomRight
        }
    }
}

// animate = false: no exit, the window is gone by the time this returns. For one
// that isn't being drawn, which can't play its exit and would still be there
// when the screen came back, and for one a slow screen takes over from.
// Nebula: the way for code to close a folder card, animated or not: a Back
// press called off before it (slid off the button) stays tracked, and
// FolderWindow would take the bare dismiss() for that Back.
fun PopupWindow.dismiss(animate: Boolean) {
    contentView?.keyDispatcherState?.reset()
    if (!animate) exitTransition = null
    dismiss()
}
