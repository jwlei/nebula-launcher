package com.supernova.launcher.ui.settings.preview

import android.graphics.Color
import android.graphics.PointF
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.view.descendants
import com.supernova.launcher.ui.BehindMove
import com.supernova.launcher.ui.HomeStepsBack
import com.supernova.launcher.ui.HomeTile
import com.supernova.launcher.ui.LaunchAnimation
import com.supernova.launcher.ui.Motion
import com.supernova.launcher.ui.NeighboursPart

// Nebula: what the App animation preview's mini home page does itself as an app
// opens and on the way back, as the launcher's HomeMotion has it. Made before
// the page is added to host: the shade goes under it.
internal class HomeStage(private val host: FrameLayout, private val home: View, private val target: View?) {
    private val density = host.resources.displayMetrics.density
    private val shade = View(host.context).apply {
        setBackgroundColor(Color.BLACK)
        alpha = 0f
    }
    private val back = StepBack()
    // Made once the page is laid out.
    private var part: NeighboursPart? = null

    // Shrink home screen, as set.
    var stepsBack = false

    init {
        val all = FrameLayout.LayoutParams.MATCH_PARENT
        host.addView(shade, FrameLayout.LayoutParams(all, all))
    }

    // ms: at normal speed, into the open.
    fun out(style: LaunchAnimation, ms: Float, icon: Rect) = moves(style, icon).forEach { it.out(ms) }

    // And into the way back.
    fun back(style: LaunchAnimation, ms: Float, icon: Rect) = moves(style, icon).forEach { it.back(ms) }

    fun reset() {
        part?.putBack()
        back.putBack()
    }

    private fun moves(style: LaunchAnimation, icon: Rect): List<BehindMove> = listOfNotNull(
        if (style == LaunchAnimation.NEIGHBOURS_PART) part ?: partFrom(icon).also { part = it } else null,
        back.takeIf { stepsBack }
    )

    private fun partFrom(icon: Rect): NeighboursPart {
        val rows = (home as? ViewGroup)?.getChildAt(0) as? ViewGroup
        val others = rows?.descendants.orEmpty().filter { it is ImageView && it !== target }.map { view ->
            val at = Rect(0, 0, view.width, view.height)
            host.offsetDescendantRectToMyCoords(view, at)
            HomeTile(view, at, inDock = false)
        }
        return NeighboursPart(others.toList(), PointF(icon.exactCenterX(), icon.exactCenterY()), density)
    }

    private inner class StepBack : BehindMove(Motion.MEDIUM_MS.toFloat()) {
        override fun place(out: Float) {
            home.scaleX = HomeStepsBack.scale(out)
            home.scaleY = HomeStepsBack.scale(out)
            shade.alpha = HomeStepsBack.shade(out)
        }

        override fun putBack() = place(0f)
    }
}
