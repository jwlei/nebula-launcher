package com.supernova.launcher.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.animation.LinearInterpolator
import androidx.core.view.OneShotPreDrawListener
import androidx.core.view.doOnPreDraw
import com.supernova.launcher.data.LauncherPrefs

// Nebula: something that moves on the home screen's own views on the way back
// to it. putBack: every view as it was before.
internal interface HomeMove {
    // How long the way back takes at normal speed.
    val backMs: Float
    fun back(ms: Float)
    fun putBack()
}

// One that also moves as an app opens, out to `place(1f)`, and comes back from
// wherever it had got to; from all the way out when it is made for the return.
internal abstract class BehindMove(val outMs: Float) : HomeMove {
    private var at = 1f
    private var turnedAt = 1f

    abstract fun place(out: Float)

    fun out(ms: Float) {
        at = Motion.OUT.getInterpolation((ms / outMs).coerceIn(0f, 1f))
        place(at)
    }

    fun turn() {
        turnedAt = at
    }

    override val backMs = Motion.MEDIUM_MS.toFloat()

    override fun back(ms: Float) = place(turnedAt * (1f - Motion.OUT.getInterpolation((ms / backMs).coerceIn(0f, 1f))))
}

// Nebula: plays the home screen's moves (HomeMotion), one set at a time: out
// as an app opens, back as the home screen does, and `end` at any moment.
internal class HomeMoves(private val root: ViewGroup, private val prefs: () -> LauncherPrefs) {
    private enum class Phase { REST, OUT, BACK }

    private var phase = Phase.REST
    private var moves: List<HomeMove> = emptyList()
    private var animator: ValueAnimator? = null
    private var firstFrame: FirstFrame? = null

    val isOut: Boolean get() = phase == Phase.OUT
    val isGoingOut: Boolean get() = isOut && animator != null

    fun out(moving: List<BehindMove>) {
        if (moving.isEmpty()) return
        phase = Phase.OUT
        moves = moving
        play(moving.maxOf { it.outMs }) { ms -> moving.forEach { it.out(ms) } }
    }

    // From where the way out got to; nothing when it isn't out.
    fun turnBack() {
        if (!isOut) return
        stopAnimator()
        moves.forEach { (it as? BehindMove)?.turn() }
        playBack(0L)
    }

    // The views are where the way back starts in the first frame drawn, and
    // move `lateMs` after it: the frames before belong to no one yet.
    fun back(lateMs: Long, make: () -> List<HomeMove>) {
        end()
        phase = Phase.BACK
        firstFrame = FirstFrame(root, before = {
            moves = make()
            moves.forEach { it.back(0f) }
        }, after = { playBack(lateMs) })
    }

    fun end() {
        firstFrame?.cancel()
        firstFrame = null
        stopAnimator()
        moves.forEach { it.putBack() }
        moves = emptyList()
        phase = Phase.REST
    }

    private fun playBack(lateMs: Long) {
        phase = Phase.BACK
        val back = moves
        if (back.isEmpty()) return end()
        play(back.maxOf { it.backMs }, lateMs, ::end) { ms -> back.forEach { it.back(ms) } }
    }

    // ms: at normal speed. Each move eases by itself.
    private fun play(ms: Float, lateMs: Long = 0L, done: () -> Unit = {}, frame: (Float) -> Unit) {
        animator = ValueAnimator.ofFloat(0f, ms).apply {
            duration = Animations.duration(prefs(), ms.toLong())
            startDelay = lateMs
            interpolator = LinearInterpolator()
            addUpdateListener { frame(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    animator = null
                    done()
                }
            })
            start()
        }
    }

    private fun stopAnimator() {
        animator?.let {
            it.removeAllListeners()
            it.cancel()
        }
        animator = null
    }
}

// `before` ahead of the next frame, laid out by then, and `after` once that
// frame is drawn.
private class FirstFrame(private val root: ViewGroup, before: () -> Unit, private val after: () -> Unit) :
    ViewTreeObserver.OnDrawListener {

    private var drawn = false
    private val start = Runnable {
        root.viewTreeObserver.removeOnDrawListener(this)
        after()
    }
    private val ahead: OneShotPreDrawListener = root.doOnPreDraw {
        root.viewTreeObserver.addOnDrawListener(this)
        before()
    }

    init {
        root.invalidate()
    }

    override fun onDraw() {
        if (!drawn) root.post(start)
        drawn = true
    }

    fun cancel() {
        ahead.removeListener()
        root.removeCallbacks(start)
        root.viewTreeObserver.removeOnDrawListener(this)
    }
}
