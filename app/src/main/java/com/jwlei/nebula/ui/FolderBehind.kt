package com.jwlei.nebula.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.graphics.drawable.toDrawable
import kotlin.math.roundToInt

// Nebula: what lies behind an open folder, the home screen or the drawer,
// darkened and blurred, each by its own amount for the two places
// (FolderBehindEffect).
//
// A window of its own under the folder's, as the glass's blur is (FolderBlur)
// and for the same reason: the folder's PopupWindow has no Window to ask a
// blur of, and it stops at the system bars, where a shade drawn in it would
// leave two bright bands. This one fills the screen, bars and cutout
// included, and takes no touches.
//
// The shade works on every Android; the blur from Android 12, on a phone
// that blurs behind windows (WindowBlur.isSupported), One UI's own included.
//
// One folder's goes on to the next that opens in its place (FolderBehindCards).
class FolderBehind(context: Context, private var full: Strength) : FolderBehindCards.Shade {

    // How dark, of 255, and how blurred.
    data class Strength(val shade: Int, val radiusPx: Int) {
        fun towards(to: Strength, part: Float) = Strength(
            (shade + (to.shade - shade) * part).roundToInt(),
            (radiusPx + (to.radiusPx - radiusPx) * part).roundToInt()
        )

        companion object {
            val NONE = Strength(0, 0)
        }
    }

    private val dialog = Dialog(context, android.R.style.Theme_Panel)
    private val window = checkNotNull(dialog.window)
    private val shade = Color.BLACK.toDrawable()
    // Asked once there is something to blur.
    private val samsung by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !window.windowManager.isCrossWindowBlurEnabled && SamsungBlur.isSupported(context)
    }
    // What Samsung's blur on the root was last given.
    private var samsungRadius = 0
    private var ramp: ValueAnimator? = null
    private var now = Strength.NONE
    private var gone = false

    override val isUp: Boolean get() = !gone && dialog.isShowing

    init {
        shade.alpha = 0
        // The shade is the content's, so One UI's blur, which swaps the
        // root's background for its own, leaves it be.
        dialog.setContentView(View(context).apply { background = shade })
        // Android blurs where the root draws its background: all of it.
        window.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        window.setWindowAnimations(0)
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        window.attributes = window.attributes.apply {
            // A panel takes the activity window's token, as a popup does.
            type = WindowManager.LayoutParams.TYPE_APPLICATION_PANEL
            gravity = Gravity.TOP or Gravity.START
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                setFitInsetsTypes(0)
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    // Before the folder's window, and its glass's blur, so both lie over it.
    override fun show() {
        dialog.show()
    }

    override fun fadeIn(durationMs: Long) = rampTo(full, durationMs) {}

    override fun clear(durationMs: Long) = rampTo(Strength.NONE, durationMs) {}

    override fun fadeOut(durationMs: Long) = rampTo(Strength.NONE, durationMs, ::dismiss)

    override fun turnTo(strength: Strength) {
        ramp?.cancel()
        full = strength
    }

    override fun dismiss() {
        if (gone) return
        gone = true
        ramp?.cancel()
        if (dialog.isShowing) dialog.dismiss()
    }

    private fun rampTo(to: Strength, durationMs: Long, onEnd: () -> Unit) {
        if (gone) return
        ramp?.cancel()
        if (durationMs <= 0L) {
            apply(to)
            onEnd()
            return
        }
        val from = now
        ramp = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = Motion.OUT
            addUpdateListener { apply(from.towards(to, it.animatedValue as Float)) }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false

                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (!cancelled) onEnd()
                }
            })
            start()
        }
    }

    // Properties only: no relayout, and both land with the window's next frame.
    private fun apply(strength: Strength) {
        val blurred = now.radiusPx
        now = strength
        if (gone) return
        shade.alpha = strength.shade
        val radius = strength.radiusPx
        if (radius == blurred || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (samsung) applySamsung(radius) else window.setBackgroundBlurRadius(radius)
    }

    private fun applySamsung(radius: Int) {
        val stepped = SamsungBlur.stepped(radius)
        if (stepped == samsungRadius) return
        samsungRadius = stepped
        if (stepped == 0) {
            SamsungBlur.clear(window.decorView)
        } else {
            SamsungBlur.apply(window.decorView, stepped, Color.TRANSPARENT, FloatArray(CORNERS))
        }
    }

    companion object {
        // folderDim while it was never set (dimFor).
        const val DIM_AUTO = -1
        // All black, the system bars and what a see-through card shows too.
        const val DIM_MAX = 100
        const val BLUR_MAX = 100
        const val FULL_SCREEN_DIM = 70
        private const val PERCENT = 100f
        private const val OPAQUE = 255
        private const val CORNERS = 4

        // The shade in percent: the setting's, or until it is set the one
        // the Folders page's way of opening always had (none around a
        // window, FULL_SCREEN_DIM behind a full-screen folder).
        fun dimFor(stored: Int, fullScreen: Boolean): Int = when {
            stored != DIM_AUTO -> stored.coerceIn(0, DIM_MAX)
            fullScreen -> FULL_SCREEN_DIM
            else -> 0
        }

        // The shade behind one folder, opening as mode (its own way, or the
        // page's) over the home screen or the drawer. Unset, it goes by mode
        // alone: a window has none, also where the Folders page opens full
        // screen, and its bar reads another (FolderBehindEffect.shown).
        fun dimOf(prefs: com.jwlei.nebula.data.LauncherPrefs, mode: FolderMode, over: FolderOver): Int =
            dimFor(FolderBehindEffect.DARKEN.read(prefs).at(over).now, mode == FolderMode.IMMERSIVE)

        // The blur behind one folder, in percent.
        fun blurOf(prefs: com.jwlei.nebula.data.LauncherPrefs, over: FolderOver): Int =
            FolderBehindEffect.BLUR.shown(prefs, over)

        fun alphaOf(dimPercent: Int): Int = (OPAQUE * dimPercent.coerceIn(0, DIM_MAX) / PERCENT).roundToInt()

        // Black at the shade's strength, for a view that draws it itself.
        fun shade(dimPercent: Int): Int = Color.argb(alphaOf(dimPercent), 0, 0, 0)

        // The blur's radius in px, 0 where it can't show.
        fun radiusPx(context: Context, blurPercent: Int): Int =
            if (blurPercent <= 0 || !WindowBlur.isSupported(context)) {
                0
            } else {
                (
                    WindowBlur.MAX_RADIUS_DP * context.resources.displayMetrics.density *
                        blurPercent.coerceAtMost(BLUR_MAX) / PERCENT
                    ).roundToInt()
            }

        fun strengthOf(context: Context, dimPercent: Int, blurPercent: Int) =
            Strength(alphaOf(dimPercent), radiusPx(context, blurPercent))
    }
}
