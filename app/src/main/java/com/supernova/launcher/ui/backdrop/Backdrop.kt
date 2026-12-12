package com.supernova.launcher.ui.backdrop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewTreeObserver
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.SurfaceId
import java.util.Collections
import java.util.WeakHashMap
import kotlin.math.abs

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

    // The capture blurred, by the blur a strength comes to: the launcher's
    // surfaces share a few, a settings slider walks through the rest. Only
    // touched on the main thread; the blurring itself runs on
    // BackdropStore.worker, and a draw meanwhile takes the nearest kept.
    private val blurred = object : LinkedHashMap<BackdropStore.BlurSize, Bitmap>(CACHED, LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<BackdropStore.BlurSize, Bitmap>?) =
            size > CACHED
    }
    private val pending = mutableSetOf<BackdropStore.BlurSize>()
    // Raised with each new capture, so a blur of the one before that ends
    // late is dropped.
    private var generation = 0
    private var loading = false
    private val main = Handler(Looper.getMainLooper())

    // Every view a BackdropDrawable has drawn on, to redraw when the image
    // changes and whenever it moves on screen.
    private val views: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())

    fun supported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun wanted(): Boolean = supported() &&
        (BackdropStrength.surfaces.any { BackdropStrength.of(prefs, it) > 0 } ||
            com.supernova.launcher.widget.BlurPanels.anyBlur)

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

    // Told after each new capture: a settings note that asked for one.
    val onKept = mutableSetOf<() -> Unit>()

    // A new capture, from BackdropCapture, with the blurs the surfaces use
    // already made on the worker (ready), so they don't blink as it lands.
    // fresh: just taken, so saved and told; not when read back from disk.
    fun keep(
        context: Context,
        capture: BackdropStore.Saved,
        ready: Map<BackdropStore.BlurSize, Bitmap> = emptyMap(),
        fresh: Boolean = true
    ) {
        raw = capture
        loaded = true
        generation++
        pending.clear()
        blurred.clear()
        blurred.putAll(ready)
        views.forEach(View::invalidate)
        if (fresh) {
            BackdropStore.write(context, capture)
            onKept.toList().forEach { it() }
        }
    }

    // The capture blurred at strength, as taken at 0; null without a
    // capture. Never blurs or reads the disk here, on the main thread inside
    // a draw: a blur not made yet is asked of the worker, and meanwhile the
    // nearest one kept stands in (null for none, drawing the colour alone).
    fun image(context: Context, strength: Int): Bitmap? {
        val source = raw?.image
        if (source == null) load(context)
        if (source == null || strength == 0) return source
        val size = BackdropStore.size(strength, context.resources.displayMetrics.density)
        val kept = blurred[size]
        if (kept == null) request(source, size)
        return kept ?: blurred.entries.minByOrNull { abs(it.key.reach - size.reach) }?.value
    }

    private fun request(source: Bitmap, size: BackdropStore.BlurSize) {
        if (!pending.add(size)) return
        val asked = generation
        BackdropStore.worker.execute {
            val image = runCatching { BackdropStore.blurred(source, size) }.getOrNull()
            main.post {
                if (asked != generation) return@post
                pending.remove(size)
                if (image != null) {
                    blurred[size] = image
                    views.forEach(View::invalidate)
                }
            }
        }
    }

    // The picture on disk read, and the blurs in use made, on the worker.
    private fun load(context: Context) {
        if (loaded || loading) return
        loading = true
        val app = context.applicationContext
        val sizes = BackdropStore.sizes(prefs, context.resources.displayMetrics.density)
        BackdropStore.worker.execute {
            val saved = BackdropStore.read(app)
            val ready = saved?.let { BackdropStore.blurAll(it.image, sizes) }.orEmpty()
            main.post {
                loading = false
                // A capture kept, or the picture read for BackdropAge,
                // meanwhile: that one stands.
                if (!loaded && saved != null) keep(app, saved, ready, fresh = false)
                loaded = true
            }
        }
    }

    fun track(view: View) {
        if (views.add(view)) Tracker(view)
    }

    // The capture as taken, read from disk the first time; null for none.
    // For BackdropAge, which must know now; drawing reads it through load.
    fun saved(context: Context): BackdropStore.Saved? {
        if (!loaded) {
            loaded = true
            raw = BackdropStore.read(context)
            views.forEach(View::invalidate)
        }
        return raw
    }

    // Nebula: whether the store is known to hold no capture: read, and
    // nothing there. Not while it is still being read, so a preview doesn't
    // flash the sample before the real picture lands.
    val knownMissing: Boolean get() = loaded && raw == null

    private const val CACHED = 8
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
