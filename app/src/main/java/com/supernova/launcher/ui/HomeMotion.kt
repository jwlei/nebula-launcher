package com.supernova.launcher.ui

import android.graphics.PointF
import android.graphics.Rect
import android.os.Bundle
import android.view.View
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.ActivityLauncherBinding

// Nebula: the home screen's part of opening an app and of coming back, which
// moves its own views and always puts them back: as the app covers it, when
// the launch fails or is called off, when the app never covers it (a dialog, a
// small window), and on the next touch. LauncherActivity tells it what
// happens, HomeMoves plays it; LaunchPrelude draws what lies over the home
// screen.
internal class HomeMotion(
    private val binding: ActivityLauncherBinding,
    private val prefs: () -> LauncherPrefs,
    // The drawer, search or the feed is over the home screen.
    private val isCovered: () -> Boolean
) {
    // What an app opened from here moved, to come back on the return.
    private class Left(val from: PointF?, val back: Boolean) {
        fun moves(binding: ActivityLauncherBinding): List<BehindMove> = listOfNotNull(
            from?.let { NeighboursPart.of(binding, it) },
            if (back) HomeStepsBack.of(binding) else null
        )
    }

    private val moves = HomeMoves(binding.root, prefs)
    // The app has been asked for: nothing calls it off from then on.
    private var asked = false
    private var left: Left? = null
    // Out of sight since it was made: a launcher just started has nothing to
    // come back to.
    private var wasAway = false
    private val notCovered = Runnable { moves.turnBack() }

    // The way out is playing: a second tap waits it out.
    val isOpening: Boolean get() = moves.isGoingOut

    // An app is opened from `bounds` on the screen, null with no icon there.
    // At the tap for a style that starts the app later; else `following` calls it.
    fun opens(bounds: Rect?) {
        if (moves.isOut && !asked) return
        end()
        left = if (Animations.enabled(prefs())) {
            val from = bounds?.takeIf { NeighboursPart.isOn(prefs()) && !isCovered() }
            Left(from?.let { middleIn(binding.root, it) }, HomeStepsBack.isOn(prefs()))
        } else {
            null
        }
        if (!isCovered()) left?.moves(binding)?.let(moves::out)
    }

    // The launch with the home screen's part round it.
    fun following(launch: (Rect?, Bundle?) -> Boolean): (Rect?, Bundle?) -> Boolean = { bounds, options ->
        opens(bounds)
        launch(bounds, options).also { started ->
            if (!started) {
                left = null
                end()
            } else if (moves.isOut) {
                asked = true
                binding.root.postDelayed(notCovered, COVERED_BY_MS)
            }
        }
    }

    // Whether Returning home plays as the launcher comes back in front.
    fun arrives(cameBack: Boolean, justUnlocked: Boolean): Boolean = cameBack && wasAway && !isCovered() &&
        Animations.enabled(prefs()) && ReturningHome.played(prefs(), justUnlocked) != ReturningHome.NONE

    // Back in front. cameBack: something covered the launcher meanwhile, an
    // app that is on its way off the screen unless justUnlocked. measure: run
    // with every icon laid out and in its place.
    fun resumed(cameBack: Boolean, arrives: Boolean, justUnlocked: Boolean, measure: () -> Unit) {
        val opened = left
        left = null
        val plays = Animations.enabled(prefs()) && !isCovered()
        if (!cameBack) {
            notCovered.run()
        } else if (plays && (arrives || opened != null)) {
            moves.back(lateMs = if (justUnlocked) 0L else APP_LEAVES_MS) {
                if (arrives) measure()
                returnOf(opened, arrives)
            }
        }
    }

    // Returning home moves the icons itself, so Neighbours part's stay.
    private fun returnOf(opened: Left?, arrives: Boolean): List<HomeMove> = if (arrives) {
        listOfNotNull(
            HomeArrival.of(ReturningHome.of(prefs()), binding),
            if (opened?.back == true) HomeStepsBack.of(binding) else null
        )
    } else {
        opened?.moves(binding).orEmpty()
    }

    fun stopped() {
        wasAway = true
        end()
    }

    fun paused() {
        if (moves.isOut && asked) return
        if (moves.isOut) left = null
        end()
    }

    // A press: the icons are where they look from here on. Not during the way
    // out, whose tap may be a double one.
    fun touched() {
        if (!isOpening) end()
    }

    // The screen went off: what is seen next is not a return from the app.
    fun forget() {
        left = null
    }

    private fun end() {
        binding.root.removeCallbacks(notCovered)
        asked = false
        moves.end()
    }

    private companion object {
        // An app that hasn't covered the launcher by now won't, as Circle's.
        const val COVERED_BY_MS = 1000L

        // The app left behind slides off or fades by the system's own
        // animation, which starts with the launcher's first frame: what moved
        // under it before this went unseen (Android 17).
        const val APP_LEAVES_MS = 160L
    }
}

private fun middleIn(root: View, onScreen: Rect): PointF {
    val at = IntArray(2).also(root::getLocationOnScreen)
    return PointF(onScreen.exactCenterX() - at[0], onScreen.exactCenterY() - at[1])
}
