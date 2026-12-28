package com.supernova.launcher.ui.backdrop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Size
import android.view.View
import android.view.ViewTreeObserver
import androidx.annotation.RequiresApi
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import java.util.Collections
import java.util.WeakHashMap

// Nebula: blur behind a surface (the home screen, the dock, a folder, a
// menu, the search bar, a feed card). Android won't hand a launcher its
// wallpaper, so BackdropCapture takes a screenshot of it through Nebula's
// accessibility service, with the launcher hidden for that moment. This
// keeps it, blurred at each strength asked for, and each surface's
// BackdropDrawable draws its own part of it under its colour, where the
// surface is on screen. Only the wallpaper is blurred, except behind the
// popup menu and a folder's card, which blur the icons too (BehindSurface).
// One function per thing asked of the picture: kept, read, drawn, tracked.
@Suppress("TooManyFunctions")
object Backdrop {

    // The capture is kept at a quarter of the screen's size.
    const val CAPTURE_SCALE = 4

    var prefs: LauncherPrefs = LauncherPrefs()
        private set

    // The capture as taken (screen at 1/CAPTURE_SCALE, and the screen's size).
    internal var raw: BackdropStore.Saved? = null
        private set
    val screenWidth: Int get() = raw?.screenWidth ?: 0
    val screenHeight: Int get() = raw?.screenHeight ?: 0
    val hasImage: Boolean get() = raw != null

    // The screen as it is turned now, asked once for each turn: every draw
    // of the blur needs it, and the answer is a system call.
    private var turned: Size? = null
    private var loaded = false

    // The capture blurred, for every strength (BlurLadder). A new capture
    // brings new ones, so a blur of the one before that ends late is lost.
    private var levels: BlurLevels? = null

    // The picture of the screen turned the other way, or of a foldable's
    // other side, with its blurs: turned back, it is used again (turned), and
    // the home screen needn't blink for one it had.
    private class Kept(val saved: BackdropStore.Saved, val levels: BlurLevels)
    private var aside: Kept? = null
    // The screen's density once a blur slider has been open, 0 before: a
    // capture landing meanwhile gets all its blurs made too.
    private var warmDensity = 0f
    private var loading = false
    private val main = Handler(Looper.getMainLooper())
    internal val redraw: () -> Unit = { views.forEach(View::invalidate) }

    // Every view a BackdropDrawable has drawn on, to redraw when the image
    // changes and whenever it moves on screen.
    private val views: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())

    fun supported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun wanted(): Boolean = supported() &&
        (BackdropStrength.surfaces.any { BackdropStrength.picture(prefs, it) > 0 } ||
            com.supernova.launcher.widget.BlurPanels.anyBlur || com.supernova.launcher.widget.FolderCards.anyBlur)

    fun update(next: LauncherPrefs) {
        val changed = BackdropStrength.surfaces.any {
            BackdropStrength.picture(next, it) != BackdropStrength.picture(prefs, it)
        }
        prefs = next
        // Turned off too: the surfaces drop the blur they drew.
        if (changed) views.forEach(View::invalidate)
    }

    // Once blur is on for a surface, its plain shape becomes one that can draw
    // the backdrop, colour and corners kept; turned off later, only they are
    // drawn. A border that fades needs one too (EdgeFade), blur or not, and the
    // home screen's plain colour, which draws the blur even while it is clear.
    fun apply(view: View, surface: SurfaceId) {
        val fades = SurfaceBorder.fades(surface, StyleConfig.decode(prefs.styleConfig).effective(surface))
        if (!supported() || BackdropStrength.of(prefs, surface) == 0 && !fades) return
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

    // A new capture, from BackdropCapture, with the blurs the surfaces use
    // already made on the worker (ready), so they don't blink as it lands.
    // fresh: just taken, so saved and told; not when read back from disk.
    fun keep(
        context: Context,
        capture: BackdropStore.Saved,
        ready: Map<BlurLadder.BlurSize, Bitmap> = emptyMap(),
        fresh: Boolean = true
    ) {
        val before = raw?.let { saved -> levels?.let { Kept(saved, it) } }
        aside = listOfNotNull(before, aside).firstOrNull { BackdropAge.otherTurn(it.saved, capture) }
        raw = capture
        loaded = true
        levels = BlurLevels(capture.image, redraw).also {
            it.add(ready)
            if (warmDensity > 0f) it.warm(warmDensity)
        }
        redraw()
        if (fresh) BackdropStore.write(context, capture)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    internal fun screen(context: Context): Size = turned ?: BackdropAge.screen(context).also { turned = it }

    // It may have been turned, or a foldable opened or closed: asked again.
    internal fun forgetScreen() {
        turned = null
    }

    // Asked again, and the surfaces drawn anew if they had it wrong
    // (ScreenWatch).
    @RequiresApi(Build.VERSION_CODES.R)
    internal fun checkScreen(context: Context) {
        val drawn = turned ?: return
        val now = BackdropAge.screen(context)
        if (now == drawn) return
        turned = now
        redraw()
    }

    // It was: the picture put aside for the screen as it is now comes back,
    // while it is of today's wallpaper.
    @RequiresApi(Build.VERSION_CODES.R)
    internal fun turnedTo(context: Context) {
        forgetScreen()
        val now = raw?.let { saved -> levels?.let { Kept(saved, it) } }
        val back = aside?.takeIf {
            BackdropAge.covers(it.saved, screen(context)) &&
                it.saved.wallpaperId == BackdropStore.wallpaperId(context)
        }
        if (back != null && now != null) {
            raw = back.saved
            levels = back.levels
            aside = now
        }
        redraw()
    }

    // The capture blurred at strength, as taken at 0; null without a
    // capture, or while its first blur is still being made.
    internal fun picture(context: Context, strength: Int): BlurLevels.Picture? {
        if (raw == null) load(context)
        return levels?.picture(strength, context.resources.displayMetrics.density)
    }

    // A blur slider is on screen: every blur it can ask for made ahead, so
    // it only ever mixes pictures that are there.
    fun warm(context: Context) {
        warmDensity = context.resources.displayMetrics.density
        levels?.warm(warmDensity) ?: load(context)
    }

    private val onLoaded = mutableListOf<() -> Unit>()

    // Whether saved() answers with no file to read on the main thread: no
    // picture is wanted, the one on disk has been read, or a capture kept.
    // If not, it is read on the worker, and `then` runs once it is. For
    // BackdropCapture, which asks the picture's age (BackdropAge).
    fun pictureRead(context: Context, then: () -> Unit): Boolean {
        if (loaded || !wanted()) return true
        onLoaded += then
        load(context)
        return false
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
                onLoaded.toList().also { onLoaded.clear() }.forEach { it() }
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
            levels = raw?.let { BlurLevels(it.image, redraw) }
            redraw()
        }
        return raw
    }

    // Nebula: read, and no capture there. False while it is still being read, so
    // a preview doesn't flash the sample before the real picture lands.
    val knownMissing: Boolean get() = loaded && raw == null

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
