package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.view.children
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.HomeArrival
import com.supernova.launcher.ui.HomeTile
import com.supernova.launcher.ui.ReturningHome

// Nebula: the Returning home picker's preview: an app in front leaves a mini
// home page, whose icons come back as the home screen's do (HomeArrival), the
// bottom row as the dock, on a loop. The app's fade stands for the phone's own;
// the icons move as fast as on this phone, or at normal speed by the pill.
@android.annotation.SuppressLint("ViewConstructor")
internal class ReturnPreviewView(
    context: Context,
    prefs: LauncherPrefs,
    icons: List<Drawable>,
    columns: Int
) : FrameLayout(context), SpeedPreview {

    private val density = context.resources.displayMetrics.density
    private val home = MotionPreviewParts.page(context, icons, columns)
    private val app = View(context).apply { setBackgroundColor(context.getColor(R.color.surface)) }
    private val speed = PreviewSpeed.of(context, prefs)
    private var kind = ReturningHome.NONE
    private var arrival: HomeArrival? = null
    private val clock = PreviewClock(this, ::onFrame, holdsStill = { speed.shown == 0f })

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        val all = LayoutParams.MATCH_PARENT
        addView(home, LayoutParams(all, all))
        addView(app, LayoutParams(all, all))
        app.alpha = 0f
    }

    fun show(kind: ReturningHome) {
        this.kind = kind
        replay()
    }

    override val offersNormal: Boolean get() = speed.offersNormal

    override var atNormal: Boolean
        get() = speed.normal
        set(value) {
            speed.normal = value
            replay()
        }

    fun replay() {
        rest()
        if (isAttachedToWindow) clock.restart()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        clock.restart()
    }

    override fun onDetachedFromWindow() {
        clock.stop()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rest()
    }

    // The next frame measures the icons again.
    private fun rest() {
        arrival?.putBack()
        arrival = null
    }

    private fun onFrame(elapsed: Long) {
        // A slow phone's loop waits for the icons.
        val backMs = (arrival?.backMs ?: 0f) * speed.shown
        val t = elapsed % maxOf(LOOP_MS, APP_MS + backMs.toLong() + REST_MS)
        val back = t - APP_MS
        app.alpha = 1f - (back / LEAVES_MS).coerceIn(0f, 1f)
        if (home.width == 0) return
        val moves = arrival ?: HomeArrival.of(kind, tiles(), width, height, density).also { arrival = it }
        moves?.back((back / speed.shown).coerceIn(0f, moves.backMs))
    }

    private fun tiles(): List<HomeTile> {
        val rows = (home.getChildAt(0) as ViewGroup).children.toList()
        return rows.flatMapIndexed { index, row ->
            (row as ViewGroup).children.filter { (it as? ImageView)?.drawable != null }.map { icon ->
                val at = Rect(0, 0, icon.width, icon.height)
                offsetDescendantRectToMyCoords(icon, at)
                HomeTile(icon, at, inDock = index == rows.lastIndex)
            }
        }
    }

    private companion object {
        // The app in front, how it leaves, and the whole loop.
        const val APP_MS = 700L
        const val LEAVES_MS = 150f
        const val LOOP_MS = 2600L
        const val REST_MS = 700L
    }
}
