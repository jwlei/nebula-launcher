package com.supernova.launcher.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import androidx.core.view.OneShotPreDrawListener
import androidx.core.view.doOnPreDraw
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// The launcher's part of Circle and Adaptive icon. Rects are in the root's
// coordinates. Android owns the app window throughout the transition.
class LaunchPrelude(private val root: ViewGroup) {

    private var animator: ValueAnimator? = null
    // Set once the app has been asked for: from then on nothing may cancel
    // the launch, and what is on screen only waits to be cleared.
    private var launched = false
    // Circle's circle or a card (LaunchCard), over everything.
    private var cover: Drawable? = null
    private var floating: BitmapDrawable? = null
    private var hiddenIcon: View? = null
    private var hiddenIconAlpha = 1f
    private val clearLater = Runnable { clear() }
    private var beforeReturn: OneShotPreDrawListener? = null
    private var landing: IconLanding? = null
    private val clearAtEnd = object : AnimatorListenerAdapter() {
        override fun onAnimationEnd(animation: Animator) {
            animator = null
            clear()
        }
    }

    // A prelude is playing and hasn't finished with the screen: a second
    // launch waits it out rather than stacking another over it.
    val isBusy: Boolean get() = animator != null || cover != null

    // Nebula: a card is over the screen, waiting for the app.
    val hasCard: Boolean get() = cover is LaunchCardDrawable

    // Circle: a circle of [color] grows from [centerX, centerY] over the
    // whole root, then [onFilled] starts the app, which fades in over it.
    // The circle stays until the app covers the launcher (clear, on stop).
    fun circle(centerX: Float, centerY: Float, color: Int, durationMs: Long, onFilled: () -> Unit) {
        val drawable = CircleDrawable(centerX, centerY, color)
        cover(drawable, Fill(durationMs, CIRCLE_EASE, asksAt = 1f), { drawable.progress = it }, onFilled)
    }

    // Nebula: a card with the icon in it fills the screen (LaunchCard), as
    // with Circle, but the app is asked for while the last of it fills.
    internal fun card(card: LaunchCardDrawable, durationMs: Long, onFilled: () -> Unit) =
        cover(card, Fill(durationMs, Motion.OUT, LaunchCard.ASKS_AT), { card.progress = it }, onFilled)

    // Nebula: asksAt: how much is covered, of 1, when the app is started.
    private class Fill(val durationMs: Long, val ease: TimeInterpolator, val asksAt: Float)

    private fun cover(
        drawable: Drawable,
        fill: Fill,
        show: (Float) -> Unit,
        onFilled: () -> Unit
    ) {
        clear()
        drawable.setBounds(0, 0, root.width, root.height)
        root.overlay.add(drawable)
        cover = drawable
        launched = false
        val pending = PendingLaunch()
        fun ask() {
            if (!pending.take()) return
            launched = true
            onFilled()
            // An app that never hides the launcher (a translucent or
            // floating one) mustn't leave it painted over. A launch that
            // failed has cleared it already.
            if (cover === drawable) root.postDelayed(clearLater, COVER_HOLD_MS)
        }
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = fill.durationMs
            interpolator = fill.ease
            addUpdateListener {
                val shown = it.animatedValue as Float
                show(shown)
                if (shown >= fill.asksAt) ask()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationCancel(animation: Animator) = pending.callOff()

                override fun onAnimationEnd(animation: Animator) {
                    animator = null
                    ask()
                    if (!launched) clear()
                }
            })
            start()
        }
    }

    // Lift the tapped icon as the app starts. Its original stays hidden
    // until the app covers home, or the animation ends for a floating app.
    fun liftIcon(
        icon: View,
        iconRect: RectF,
        snapshot: Bitmap,
        cellHeight: Float,
        speed: Float
    ) {
        clear()
        val lift = IconLift(
            iconRect.left, iconRect.top, iconRect.width(), iconRect.height(),
            root.width.toFloat(), root.height.toFloat(), cellHeight
        )
        val drawable = BitmapDrawable(root.resources, snapshot)
        root.overlay.add(drawable)
        floating = drawable
        hiddenIcon = icon
        hiddenIconAlpha = icon.alpha
        icon.alpha = 0f
        launched = true
        val bounds = Rect()
        val placed = RectF()
        fun place(ms: Float) {
            lift.place(ms, iconRect, placed)
            bounds.set(
                placed.left.roundToInt(), placed.top.roundToInt(), placed.right.roundToInt(), placed.bottom.roundToInt()
            )
            drawable.bounds = bounds
            drawable.alpha = (lift.alpha(ms) * 255).roundToInt()
        }
        place(0f)
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = (IconLift.TOTAL_MS * speed).toLong().coerceAtLeast(1L)
            interpolator = LinearInterpolator()
            addUpdateListener {
                val ms = it.animatedFraction * IconLift.TOTAL_MS
                if (drawable.alpha > 0) place(ms)
            }
            addListener(clearAtEnd)
        }
        animator?.start()
    }

    // Nebula: with Open from icon off the lift comes first, and [onHandOff]
    // starts the app from the lifted picture's bounds once it has nearly
    // faded (IconLift). Until then the launch can still be called off.
    fun liftIcon(
        icon: View,
        iconRect: RectF,
        snapshot: Bitmap,
        cellHeight: Float,
        speed: Float,
        onHandOff: (Rect) -> Unit
    ) {
        liftIcon(icon, iconRect, snapshot, cellHeight, speed)
        val picture = floating ?: return
        launched = false
        animator?.addUpdateListener {
            if (!launched && picture.alpha < IconLift.HAND_OFF_ALPHA * 255) {
                launched = true
                onHandOff(Rect(picture.bounds))
            }
        }
    }

    // Wait for layout so the returning app can find its original icon.
    fun settleIcon(speed: Float, measureTarget: () -> View?) {
        clear()
        beforeReturn = root.doOnPreDraw {
            beforeReturn = null
            val icon = measureTarget() ?: return@doOnPreDraw
            val motion = IconLanding(icon)
            landing = motion
            animator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = (IconLanding.SETTLE_MS * speed).toLong()
                interpolator = LinearInterpolator()
                addUpdateListener { motion.place(it.animatedFraction) }
                addListener(clearAtEnd)
            }
            animator?.start()
        }
    }

    // Restore hit targets before a new touch, even during the first frame.
    fun finishReturn() {
        if (beforeReturn != null || landing != null) clear()
    }

    // Pressing home (or anything else that pauses the launcher) before the
    // app has been asked for calls the launch off.
    fun cancelPending() {
        finishReturn()
        if (!launched) animator?.cancel()
    }

    // Everything off the screen and the tapped icon back: once the app covers
    // the launcher, or when a launch failed.
    fun clear() {
        beforeReturn?.removeListener()
        beforeReturn = null
        root.removeCallbacks(clearLater)
        animator?.let {
            animator = null
            it.removeAllListeners()
            it.cancel()
        }
        cover?.let { root.overlay.remove(it) }
        cover = null
        landing?.place(1f)
        landing = null
        floating?.let { root.overlay.remove(it) }
        floating = null
        hiddenIcon?.alpha = hiddenIconAlpha
        hiddenIcon = null
        launched = false
    }

    // The circle, drawn over DragLayer's children: centered on the icon,
    // its radius at full progress reaching the root's farthest corner.
    private class CircleDrawable(
        private val centerX: Float,
        private val centerY: Float,
        color: Int
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

        var progress = 0f
            set(value) {
                field = value
                invalidateSelf()
            }

        override fun draw(canvas: Canvas) {
            if (progress <= 0f) return
            val reach = hypot(
                max(bounds.width() - centerX, centerX),
                max(bounds.height() - centerY, centerY)
            )
            canvas.drawCircle(centerX, centerY, reach * progress, paint)
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    companion object {
        // How long the filled circle may outstay a launch that never stops
        // the launcher.
        private const val COVER_HOLD_MS = 1000L
        // Nebula: Circle's fill at normal speed (LauncherActivity), and the
        // curves the launcher's own launch animations run on, shared with
        // the App animation preview (LaunchStage).
        const val CIRCLE_FILL_MS = 280L
        internal val CIRCLE_EASE: TimeInterpolator = DecelerateInterpolator()
        // Launcher3's AGGRESSIVE_EASE and EXAGGERATED_EASE.
        internal val AGGRESSIVE_EASE: TimeInterpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
        internal val EXAGGERATED_EASE: TimeInterpolator = PathInterpolator(
            android.graphics.Path().apply {
                moveTo(0f, 0f)
                cubicTo(0.05f, 0f, 0.133333f, 0.08f, 0.166666f, 0.4f)
                cubicTo(0.225f, 0.94f, 0.5f, 1f, 1f, 1f)
            }
        )
    }
}

// On button Back the system fades the task over home. Let the original
// icon settle in its slot without moving its label or the grid.
internal class IconLanding(private val icon: View) {
    private val scaleX = icon.scaleX
    private val scaleY = icon.scaleY

    fun place(progress: Float) {
        val scale = 1f + EXTRA_SCALE * (1f - EASE.getInterpolation(progress))
        icon.scaleX = scaleX * scale
        icon.scaleY = scaleY * scale
    }

    companion object {
        const val SETTLE_MS = 450L
        private val EASE = AccelerateDecelerateInterpolator()
        private const val EXTRA_SCALE = 0.1f
    }
}

// The Adaptive icon timeline: Launcher3 QuickStep's app-open curves, run on
// the launcher's side as a launcher can't move the app's window. The
// icon heads for the screen's center, growing toward covering the screen's
// short side, and fades out fast as the system scales up the app. The fractions
// are before easing; times are in ms at normal speed.
class IconLift(
    iconLeft: Float,
    iconTop: Float,
    iconWidth: Float,
    iconHeight: Float,
    windowWidth: Float,
    windowHeight: Float,
    cellHeight: Float
) {
    val dx = windowWidth / 2f - (iconLeft + iconWidth / 2f)
    val dy = windowHeight / 2f - (iconTop + iconHeight / 2f)

    // An icon in the screen's lower half, or about level with its middle,
    // rises on the long curve; one higher up drops on shorter ones.
    val upward = iconTop > windowHeight / 2f || abs(dy) < cellHeight
    val xMs = if (upward) 250f else 360f
    val yMs = if (upward) 450f else 200f
    val fadeMs = if (upward) 50f else 40f
    val endScale = max(
        min(windowWidth, windowHeight) / iconWidth,
        min(windowWidth, windowHeight) / iconHeight
    )

    // Nebula: when the app is started with Open from icon off: the first
    // moment the icon's alpha is under HAND_OFF_ALPHA.
    val handOffMs = FADE_DELAY_MS + fadeMs * (1f - HAND_OFF_ALPHA)

    fun xProgress(ms: Float) = fraction(ms, 0f, xMs)
    fun yProgress(ms: Float) = fraction(ms, 0f, yMs)
    fun scaleProgress(ms: Float) = fraction(ms, 0f, TOTAL_MS)
    fun alpha(ms: Float) = 1f - fraction(ms, FADE_DELAY_MS, fadeMs)

    // Nebula: where the lifted icon is `ms` into the timeline, from where
    // it was (icon), eased as Launcher3 eases it.
    fun place(ms: Float, icon: RectF, out: RectF) {
        val scale = 1f + (endScale - 1f) * LaunchPrelude.EXAGGERATED_EASE.getInterpolation(scaleProgress(ms))
        val centerX = icon.centerX() + dx * LaunchPrelude.AGGRESSIVE_EASE.getInterpolation(xProgress(ms))
        val centerY = icon.centerY() + dy * LaunchPrelude.AGGRESSIVE_EASE.getInterpolation(yProgress(ms))
        val halfWidth = icon.width() * scale / 2f
        val halfHeight = icon.height() * scale / 2f
        out.set(centerX - halfWidth, centerY - halfHeight, centerX + halfWidth, centerY + halfHeight)
    }

    private fun fraction(ms: Float, delay: Float, duration: Float) =
        ((ms - delay) / duration).coerceIn(0f, 1f)

    companion object {
        const val TOTAL_MS = 450f
        const val FADE_DELAY_MS = 25f
        const val HAND_OFF_ALPHA = 0.13f
    }
}
