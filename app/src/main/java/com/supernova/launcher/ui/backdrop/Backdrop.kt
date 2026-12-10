package com.supernova.launcher.ui.backdrop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.GradientDrawable
import androidx.core.graphics.scale
import android.os.Build
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.SurfaceId
import java.util.Collections
import java.util.WeakHashMap
import kotlin.math.roundToInt

// Nebula: blur behind a surface (the dock, a folder, the drawer, a menu, the
// search bar, a feed card). Android won't hand a launcher its wallpaper, so
// BackdropCapture takes a screenshot of it through Nebula's accessibility
// service, with the launcher hidden for that moment. This keeps it small and
// blurred, and each surface's BackdropDrawable draws its own part of it under
// its colour, where the surface is on screen. Only the wallpaper is blurred:
// the icons on the home screen behind a folder are not.
object Backdrop {

    // The capture is kept at a quarter of the screen's size and blurred at a
    // quarter of that: a blur needs no detail, and drawn large, the small
    // image comes out smooth.
    const val CAPTURE_SCALE = 4
    private const val BLUR_SCALE = 4

    // Strength 100: a blur this many dp wide on screen.
    private const val MAX_RADIUS_DP = 48
    private const val PERCENT = 100

    var prefs: LauncherPrefs = LauncherPrefs()
        private set

    // The capture as taken (screen at 1/CAPTURE_SCALE, and the screen's size).
    private var raw: BackdropStore.Saved? = null
    val screenWidth: Int get() = raw?.screenWidth ?: 0
    val screenHeight: Int get() = raw?.screenHeight ?: 0
    private var loaded = false

    // raw, blurred at the strength set.
    var image: Bitmap? = null
        private set
    private var blurredAt = -1

    // Every view a BackdropDrawable has drawn on, to redraw when the image
    // changes and whenever it moves on screen.
    private val views: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())

    fun supported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun wants(surface: SurfaceId): Boolean = surface.name in prefs.backdropBlur

    fun wanted(): Boolean = supported() && prefs.backdropBlur.isNotEmpty()

    fun update(context: Context, next: LauncherPrefs) {
        val changed = next.backdropBlur != prefs.backdropBlur ||
            next.backdropBlurStrength != prefs.backdropBlurStrength
        prefs = next
        if (!changed) return
        if (wanted()) {
            ensureLoaded(context)
            reblur(context)
        }
        // Turned off too: the surfaces drop the blur they drew.
        views.forEach(View::invalidate)
    }

    // A surface's plain shape becomes one that can draw the backdrop, once
    // blur is on for it. Its colour and corners stay as they were; turned
    // off later, the BackdropDrawable draws only them.
    fun apply(view: View, surface: SurfaceId) {
        if (!wants(surface) || !supported()) return
        val plain = view.background
        if (plain == null || plain.javaClass != GradientDrawable::class.java) return
        view.background = BackdropDrawable.from(plain as GradientDrawable, surface)
    }

    // True when there is no capture for the screen as it is now: none yet,
    // or one taken at another size (turned sideways, another display).
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.R)
    fun stale(context: Context): Boolean {
        ensureLoaded(context)
        val bounds = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        return raw == null || bounds.width() != screenWidth || bounds.height() != screenHeight
    }

    // A new capture, from BackdropCapture.
    fun keep(context: Context, capture: BackdropStore.Saved) {
        raw = capture
        loaded = true
        BackdropStore.write(context, capture)
        blurredAt = -1
        reblur(context)
        views.forEach(View::invalidate)
    }

    fun track(view: View) {
        if (views.add(view)) Tracker(view)
    }

    private fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        raw = BackdropStore.read(context)
    }

    private fun reblur(context: Context) {
        val source = raw?.image ?: return
        val strength = prefs.backdropBlurStrength
        if (strength == blurredAt) return
        blurredAt = strength
        val width = (source.width / BLUR_SCALE).coerceAtLeast(1)
        val height = (source.height / BLUR_SCALE).coerceAtLeast(1)
        val small = source.scale(width, height)
        val radiusPx = context.resources.displayMetrics.density * MAX_RADIUS_DP * strength / PERCENT
        val radius = (radiusPx / (CAPTURE_SCALE * BLUR_SCALE)).roundToInt()
        val pixels = IntArray(width * height).also { small.getPixels(it, 0, width, 0, 0, width, height) }
        image = Bitmap.createBitmap(BoxBlur.blur(pixels, width, radius), width, height, Bitmap.Config.ARGB_8888)
    }

    // Redraws its view whenever the view's place on screen changes: a view
    // only moved (a sliding drawer, a scrolled card) keeps the picture it
    // recorded, which would carry its old part of the wallpaper along.
    private class Tracker(private val view: View) :
        ViewTreeObserver.OnPreDrawListener, View.OnAttachStateChangeListener {

        private val last = IntArray(2)
        private val now = IntArray(2)
        private var observer: ViewTreeObserver? = null

        init {
            view.addOnAttachStateChangeListener(this)
            if (view.isAttachedToWindow) onViewAttachedToWindow(view)
        }

        override fun onViewAttachedToWindow(v: View) {
            observer = v.viewTreeObserver.also { it.addOnPreDrawListener(this) }
        }

        override fun onViewDetachedFromWindow(v: View) {
            observer?.takeIf { it.isAlive }?.removeOnPreDrawListener(this)
            observer = null
        }

        override fun onPreDraw(): Boolean {
            if (image != null && view.isShown) {
                view.getLocationOnScreen(now)
                if (!now.contentEquals(last)) {
                    now.copyInto(last)
                    view.invalidate()
                }
            }
            return true
        }
    }
}
