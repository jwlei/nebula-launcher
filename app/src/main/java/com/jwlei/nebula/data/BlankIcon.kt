package com.jwlei.nebula.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.children
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.PlainDrawable

// Nebula: "Transparent" in the icon picker (#21): nothing drawn where the icon
// is, and the place still taken, tapped and held as ever. Kept the way an
// AppIconSource pick is, under a pack name no installed package can have. No
// shape, glass or shadow is drawn for it, and it is never kept as a picture,
// as it can be shown (Marks).
object BlankIcon {

    const val PACK = "nebula:blank"

    // Its name before Nebula's code was renamed (RenamedClasses).
    private const val OLD_PACK = "supernova:blank"
    const val NAME = "blank"

    fun isBlank(pack: String?): Boolean = pack == PACK || pack == OLD_PACK

    // Whether one was ever made: most home screens have none, and then there
    // is nothing for the marks to look for.
    @Volatile
    private var made = false

    fun drawable(context: Context): Drawable = Blank(context.applicationContext).also { made = true }

    // Whether it is one, or draws one: in a folder's icon, under a badge.
    fun isIn(icon: Drawable?): Boolean = when (icon) {
        is Blank -> true
        is IconHolder -> icon.held.any(::isIn)
        is DrawableWrapper -> isIn(icon.drawable)
        else -> false
    }

    // Its own mark left out, or drawn again: what it is on draws one over all
    // the cells it takes instead (ui/BlankCells).
    fun quiet(icon: Drawable?, quiet: Boolean) {
        when (icon) {
            is Blank -> icon.quiet = quiet
            is IconHolder -> icon.held.forEach { quiet(it, quiet) }
            is DrawableWrapper -> quiet(icon.drawable, quiet)
            else -> Unit
        }
    }

    // Whether a faint checkerboard stands where each one is, to find it by
    // (#20): while Show transparent icons is on, and during a drag, which could
    // else let go over one nobody sees.
    object Marks {
        private var on = false
        private var dragging = false

        val shown: Boolean get() = on || dragging

        // root: what the icons are in. When it changes, the views that show a
        // transparent one are drawn again, and no others: this comes as a drag
        // starts and ends.
        fun show(on: Boolean, root: View) = change(root) { this.on = on }

        fun duringDrag(dragging: Boolean, root: View) = change(root) { this.dragging = dragging }

        private fun change(root: View, set: () -> Unit) {
            val before = shown
            set()
            if (shown != before && made) redraw(root)
        }

        private fun redraw(view: View) {
            if (view is ImageView && isIn(view.drawable)) {
                view.invalidate()
                // Its tile may draw the mark for it (ui/BlankCells).
                (view.parent as? View)?.invalidate()
            }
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

        var quiet = false

        override fun draw(canvas: Canvas) {
            if (!Marks.shown || quiet) return
            mark?.bounds = bounds
            mark?.draw(canvas)
        }

        // Copied, as other icons are: each place sizes its own.
        override fun getConstantState(): ConstantState = object : ConstantState() {
            override fun newDrawable(): Drawable = Blank(context)

            override fun getChangingConfigurations(): Int = 0
        }
    }

    // A drawable that draws other icons than its own.
    interface IconHolder {
        val held: List<Drawable>
    }

    private const val SIZE_PX = 48
    const val FAINT = 150
}
