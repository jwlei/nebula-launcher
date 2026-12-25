package com.supernova.launcher.ui.settings.preview

import android.graphics.PointF
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.view.descendants
import com.supernova.launcher.ui.BehindMove
import com.supernova.launcher.ui.HomeTile
import com.supernova.launcher.ui.LaunchAnimation
import com.supernova.launcher.ui.NeighboursPart

// Nebula: what the App animation preview's mini home page does itself as an app
// opens and on the way back, as the launcher's HomeMotion has it.
internal class HomeStage(private val host: FrameLayout, private val home: View, private val target: View?) {
    private val density = host.resources.displayMetrics.density
    // Made once the page is laid out.
    private var part: NeighboursPart? = null

    // ms: at normal speed, into the open.
    fun out(style: LaunchAnimation, ms: Float, icon: Rect) = moves(style, icon).forEach { it.out(ms) }

    // And into the way back.
    fun back(style: LaunchAnimation, ms: Float, icon: Rect) = moves(style, icon).forEach { it.back(ms) }

    fun reset() {
        part?.putBack()
    }

    private fun moves(style: LaunchAnimation, icon: Rect): List<BehindMove> = listOfNotNull(
        if (style == LaunchAnimation.NEIGHBOURS_PART) part ?: partFrom(icon).also { part = it } else null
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
}
