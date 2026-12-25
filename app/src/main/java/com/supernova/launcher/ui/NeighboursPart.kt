package com.supernova.launcher.ui

import android.graphics.PointF
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.ActivityLauncherBinding
import kotlin.math.hypot

// Nebula: App animation's Neighbours part: everything on the page and in the
// dock but the icon tapped moves away from it and fades, while the system
// scales the app up from it.
internal class NeighboursPart(
    private val others: List<HomeTile>,
    private val from: PointF,
    private val density: Float
) : BehindMove(OUT_MS) {

    override fun place(out: Float) = others.forEach { tile ->
        val dx = tile.at.exactCenterX() - from.x
        val dy = tile.at.exactCenterY() - from.y
        val far = hypot(dx, dy) / density
        val by = if (far > 0f) pushDp(far) / far * out else 0f
        tile.place(dx = dx * by, dy = dy * by, alpha = fade(out))
    }

    override fun putBack() = others.forEach { it.putBack() }

    companion object {
        const val OUT_MS = 200f
        // How far the nearest move, and up to where they all move that far.
        private const val PUSH_DP = 34f
        private const val NEAR_DP = 100f
        private const val FADED = 0.3f

        fun isOn(prefs: LauncherPrefs): Boolean = prefs.launchAnimation == LaunchAnimation.NEIGHBOURS_PART

        // How far one moves whose middle is that far from the tapped icon's.
        fun pushDp(distanceDp: Float): Float = PUSH_DP * minOf(1f, NEAR_DP / distanceDp)

        fun fade(out: Float): Float = 1f - (1f - FADED) * out

        fun of(binding: ActivityLauncherBinding, from: PointF): NeighboursPart {
            val others = HomeTile.all(binding).filterNot { it.at.contains(from.x.toInt(), from.y.toInt()) }
            return NeighboursPart(others, from, binding.root.resources.displayMetrics.density)
        }
    }
}
