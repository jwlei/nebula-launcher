package com.supernova.launcher.ui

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
// darkened and blurred (folderDim, folderBehindBlur).
//
// A window of its own under the folder's, as the glass's blur is (FolderBlur)
// and for the same reason: the folder's PopupWindow has no Window to ask a
// blur of, and it stops at the system bars, where a shade drawn in it would
// leave two bright bands. This one fills the screen, bars and cutout
// included, and takes no touches.
//
// The shade works on every Android; the blur from Android 12, on a phone
// that blurs behind windows (WindowBlur.isSupported), One UI's own included.
class FolderBehind private constructor(context: Context, dimPercent: Int, private val radiusPx: Int) {

    private val dialog = Dialog(context, android.R.style.Theme_Panel)
    private val window = checkNotNull(dialog.window)
    private val shade = Color.BLACK.toDrawable()
    private val shadeAlpha = alphaOf(dimPercent)
    private val samsung = radiusPx > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !window.windowManager.isCrossWindowBlurEnabled && SamsungBlur.isSupported(context)
    // What Samsung's blur on the root was last given.
    private var samsungRadius = 0
    private var ramp: ValueAnimator? = null
    private var level = 0f
    private var gone = false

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
    fun show() {
        dialog.show()
    }

    fun fadeIn(durationMs: Long) = rampTo(1f, durationMs) {}

    fun fadeOut(durationMs: Long) = rampTo(0f, durationMs, ::dismiss)

    fun dismiss() {
        if (gone) return
        gone = true
        ramp?.cancel()
        if (dialog.isShowing) dialog.dismiss()
    }

    private fun rampTo(to: Float, durationMs: Long, onEnd: () -> Unit) {
        if (gone) return
        ramp?.cancel()
        if (durationMs <= 0L) {
            setLevel(to)
            onEnd()
            return
        }
        ramp = ValueAnimator.ofFloat(level, to).apply {
            duration = durationMs
            interpolator = Motion.OUT
            addUpdateListener { setLevel(it.animatedValue as Float) }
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
    private fun setLevel(value: Float) {
        level = value
        if (gone) return
        shade.alpha = (shadeAlpha * value).roundToInt()
        if (radiusPx == 0 || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val radius = (radiusPx * value).roundToInt()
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

        // Nebula: one Darken for every folder, a window or full screen.
        // This is the Folders page's, as its row reads it, by the page's way
        // of opening; a folder that opens is shaded by its own (the next one).
        fun dimOf(prefs: com.supernova.launcher.data.LauncherPrefs): Int =
            if (com.supernova.launcher.data.DrawerExtras.of(prefs).folderDimOff) 0 else keptDim(prefs)

        // Its amount also while it is off (FolderBehindParts).
        fun keptDim(prefs: com.supernova.launcher.data.LauncherPrefs): Int {
            val page = com.supernova.launcher.ui.settings.FolderOpenRows.pageOpen(FolderLooks.page(prefs), prefs)
            val fullScreen = page == com.supernova.launcher.data.FolderOpen.FULL_SCREEN ||
                page == com.supernova.launcher.data.FolderOpen.IMMERSIVE
            return dimFor(prefs.folderDim, fullScreen)
        }

        // The shade behind one folder, opening as mode (its own way, or the
        // page's) over the home screen or the drawer. Unset, it goes by mode
        // alone: a window has none, also where the Folders page opens full
        // screen. None while it is off, nor where its own choice leaves it
        // out (FolderBehindIn).
        fun dimOf(prefs: com.supernova.launcher.data.LauncherPrefs, mode: FolderMode, over: FolderOver): Int {
            val extras = com.supernova.launcher.data.DrawerExtras.of(prefs)
            val shown = !extras.folderDimOff && extras.folderDimIn.appliesOver(over)
            return if (shown) dimFor(prefs.folderDim, mode == FolderMode.IMMERSIVE) else 0
        }

        // The Folders page's blur in percent, as its row reads it.
        fun blurOf(prefs: com.supernova.launcher.data.LauncherPrefs): Int =
            if (com.supernova.launcher.data.DrawerExtras.of(prefs).folderBlurOff) 0 else prefs.folderBehindBlur

        // The blur behind one folder, none where its own choice leaves it out.
        fun blurOf(prefs: com.supernova.launcher.data.LauncherPrefs, over: FolderOver): Int =
            if (FolderBehindIn.ofBlur(prefs).appliesOver(over)) blurOf(prefs) else 0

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

        // Null with nothing to darken or blur: no window is made then.
        fun of(context: Context, dimPercent: Int, blurPercent: Int): FolderBehind? {
            val radius = radiusPx(context, blurPercent)
            return if (dimPercent <= 0 && radius == 0) null else FolderBehind(context, dimPercent, radius)
        }
    }
}
