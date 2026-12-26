package com.supernova.launcher.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.children
import com.supernova.launcher.R
import com.supernova.launcher.ui.PlainDrawable

// Nebula: "Transparent" in the icon picker (#21): nothing drawn where the icon
// is, and the place still taken, tapped and held as ever. Kept the way an
// AppIconSource pick is, under a pack name no installed package can have. No
// shape, glass or shadow is drawn for it, and it is never kept as a picture,
// as it can be shown (Marks).
object BlankIcon {

    const val PACK = "supernova:blank"
    const val NAME = "blank"

    fun isBlank(pack: String?): Boolean = pack == PACK

    fun drawable(context: Context): Drawable = Blank(context.applicationContext)

    // Whether a faint checkerboard stands where each one is, to find it by
    // (#20): while Show transparent icons is on, and during a drag, which could
    // else let go over one nobody sees.
    object Marks {
        private var on = false
        private var dragging = false

        val shown: Boolean get() = on || dragging

        // root: what the icons are in, drawn again when it changes.
        fun show(on: Boolean, root: View) = change(root) { this.on = on }

        fun duringDrag(dragging: Boolean, root: View) = change(root) { this.dragging = dragging }

        private fun change(root: View, set: () -> Unit) {
            val before = shown
            set()
            if (shown != before) redraw(root)
        }

        private fun redraw(view: View) {
            view.invalidate()
            (view as? ViewGroup)?.children?.forEach(::redraw)
        }
    }

    private class Blank(private val context: Context) : PlainDrawable() {
        private val mark by lazy {
            AppCompatResources.getDrawable(context, R.drawable.ic_checkerboard)?.mutate()?.apply { alpha = FAINT }
        }

        // Its size is only what is told of it: every place draws an icon to fit.
        override fun getIntrinsicWidth(): Int = SIZE_PX

        override fun getIntrinsicHeight(): Int = SIZE_PX

        override fun draw(canvas: Canvas) {
            if (!Marks.shown) return
            mark?.bounds = bounds
            mark?.draw(canvas)
        }

        // Copied, as other icons are: each place sizes its own.
        override fun getConstantState(): ConstantState = object : ConstantState() {
            override fun newDrawable(): Drawable = Blank(context)

            override fun getChangingConfigurations(): Int = 0
        }
    }

    private const val SIZE_PX = 48
    private const val FAINT = 150
}
