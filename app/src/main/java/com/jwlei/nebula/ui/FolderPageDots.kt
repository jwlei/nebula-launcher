package com.jwlei.nebula.ui

import android.content.Context
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId

// Nebula: an open folder's page dots, under its apps while they take more than
// one page: the home screen's own indicator (on or off, dots or line), in the
// colour of the folder's labels, as the paged drawer has it (DrawerPageDots).
// Unlike those two it doesn't hide between turns: a folder filled to its last
// cell has nothing else to say that there is more of it.
class FolderPageDots(
    private val view: PageIndicatorView,
    private val grid: RecyclerView,
    private val look: Look?
) {

    class Look(val style: IndicatorStyle, val color: Int) {
        companion object {
            // prefs: the folder's, its own look over the settings (FolderLooks).
            fun of(context: Context, prefs: LauncherPrefs): Look {
                val folder = Styles.resolve(context, prefs).of(SurfaceId.FOLDER)
                // With the home screen's off, dots: the folder's are asked
                // for by its own Hint style (FolderHint.DOTS).
                val style = prefs.home.pageIndicatorStyle.takeUnless { it == IndicatorStyle.NONE }
                    ?: IndicatorStyle.DOTS
                return Look(style, labelColorOn(folder.text, folder.textPicked, prefs.labels.labelColor))
            }
        }
    }

    // What they take off the apps' room; none while they are off.
    val heightPx: Int = heightOf(view, look)

    init {
        grid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = follow()
        })
        // The page it opens on, and one an app taken out left behind.
        grid.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> follow() }
    }

    // As the card opens, and as its apps come and go.
    fun show(pages: Int) {
        if (look == null) return
        view.configure(look.style, pages, autoHide = false, look.color, motion = 0f)
        follow()
    }

    private fun follow() {
        // Nebula: the way the grid moves.
        val vertical = grid.layoutManager?.canScrollVertically() == true
        val width = if (vertical) grid.computeVerticalScrollExtent() else grid.computeHorizontalScrollExtent()
        if (width <= 0) return
        val offset = if (vertical) grid.computeVerticalScrollOffset() else grid.computeHorizontalScrollOffset()
        view.onPageScrolled(offset / width, offset % width / width.toFloat())
    }

    companion object {
        fun heightOf(view: PageIndicatorView, look: Look?): Int =
            if (look == null || look.style == IndicatorStyle.NONE) 0 else view.layoutParams.height
    }
}
