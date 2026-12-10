package com.supernova.launcher.ui.backdrop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.SurfaceId
import java.util.Collections
import java.util.WeakHashMap

// Nebula: blur behind a surface (the home screen, the dock, a folder, a
// menu, the search bar, a feed card). Android won't hand a launcher its
// wallpaper, so BackdropCapture takes a screenshot of it through Nebula's
// accessibility service, with the launcher hidden for that moment. This
// keeps it, blurred at each strength asked for, and each surface's
// BackdropDrawable draws its own part of it under its colour, where the
// surface is on screen. Only the wallpaper is blurred: the icons on the
// home screen behind a folder are not.
object Backdrop {

    // The capture is kept at a quarter of the screen's size.
    const val CAPTURE_SCALE = 4

    var prefs: LauncherPrefs = LauncherPrefs()
        private set

    // The capture as taken (screen at 1/CAPTURE_SCALE, and the screen's size).
    private var raw: BackdropStore.Saved? = null
    val screenWidth: Int get() = raw?.screenWidth ?: 0
    val screenHeight: Int get() = raw?.screenHeight ?: 0
    val hasImage: Boolean get() = raw != null
    private var loaded = false

    // The capture blurred, by strength: the launcher's surfaces share a few,
    // a settings slider walks through the rest.
    private val blurred = object : LinkedHashMap<Int, Bitmap>(CACHED, LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Bitmap>?) = size > CACHED
    }

    // Every view a BackdropDrawable has drawn on, to redraw when the image
    // changes and whenever it moves on screen.
    private val views: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())

    fun supported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun wanted(): Boolean = supported() && BackdropStrength.surfaces.any { BackdropStrength.of(prefs, it) > 0 }

    fun update(next: LauncherPrefs) {
        val changed = BackdropStrength.surfaces.any { BackdropStrength.of(next, it) != BackdropStrength.of(prefs, it) }
        prefs = next
        // Turned off too: the surfaces drop the blur they drew.
        if (changed) views.forEach(View::invalidate)
    }

    // A surface's plain shape becomes one that can draw the backdrop, once
    // blur is on for it. Its colour and corners stay as they were; turned
    // off later, the BackdropDrawable draws only them. The home screen's
    // plain colour too, which draws the blur even while it is clear.
    fun apply(view: View, surface: SurfaceId) {
        if (!supported() || BackdropStrength.of(prefs, surface) == 0) return
        when (val plain = view.background) {
            is BackdropDrawable -> Unit
            is ColorDrawable ->
                view.background = BackdropDrawable(surface, clearToo = true).apply { setColor(plain.color) }
            is GradientDrawable -> if (plain.javaClass == GradientDrawable::class.java) {
                view.background = BackdropDrawable.from(plain, surface)
            }
            else -> Unit
        }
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
        blurred.clear()
        BackdropStore.write(context, capture)
        views.forEach(View::invalidate)
    }

    // The capture blurred at strength (0-100), as taken at 0; null without
    // a capture.
    fun image(context: Context, strength: Int): Bitmap? {
        ensureLoaded(context)
        val source = raw?.image
        if (source == null || strength == 0) return source
        val density = context.resources.displayMetrics.density
        return blurred.getOrPut(strength) { BackdropStore.blurred(source, strength, density) }
    }

    fun track(view: View) {
        if (views.add(view)) Tracker(view)
    }

    private fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        raw = BackdropStore.read(context)
    }

    private const val CACHED = 6
    private const val LOAD_FACTOR = 0.75f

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
            if (hasImage && view.isShown) {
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
