package com.supernova.launcher.ui

import android.animation.ValueAnimator
import android.view.View
import android.view.ViewGroup
import androidx.core.animation.doOnEnd
import androidx.core.view.children
import com.supernova.launcher.R
import com.supernova.launcher.data.WorkspaceGeometry.CellRect
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Nebula: an item dropped on the home screen lands softly: a ring in its
// shape spreads from it and fades, and the icons round it give way a little
// and come back (LiveDragController, once the picture has settled). The ring
// is over layer, in the window's px.
internal class SoftLanding(private val layer: ViewGroup) {

    // An icon giving way, and which way.
    private class Pushed(val icon: View, val x: Float, val y: Float)

    private var ring: ItemRing? = null
    private var pushed = emptyList<Pushed>()
    private var motion: ValueAnimator? = null

    // cells: what the item takes on canvas, its page. before: the page's
    // views as the drop found them. One still there is waiting for the page to
    // be made anew, or on its way out of the item's place, and is left alone.
    fun land(ring: ItemRing, canvas: ViewGroup?, cells: CellRect?, before: Set<View>, ms: Long) {
        stop()
        if (ms <= 0L) return
        this.ring = ring
        layer.overlay.add(ring)
        if (canvas != null && cells != null) pushed = neighbours(canvas, cells, before)
        val reach = layer.dp(LandingMotion.NUDGE_DP)
        motion = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ms
            interpolator = null
            addUpdateListener {
                val at = it.animatedValue as Float
                val spread = Motion.OUT.getInterpolation(at)
                ring.set(LandingMotion.ringGrowth(spread), LandingMotion.ringOpacity(spread))
                val push = LandingMotion.push(at) * reach
                pushed.forEach { one ->
                    one.icon.translationX = one.x * push
                    one.icon.translationY = one.y * push
                }
            }
            doOnEnd { stop() }
            start()
        }
    }

    // Every icon back in its place, at once.
    fun stop() {
        motion.also { motion = null }?.cancel()
        ring?.let(layer.overlay::remove)
        ring = null
        pushed.forEach {
            it.icon.translationX = 0f
            it.icon.translationY = 0f
        }
        pushed = emptyList()
    }

    private fun neighbours(canvas: ViewGroup, cells: CellRect, before: Set<View>): List<Pushed> =
        canvas.children.filter { it !in before && isAtRest(it) }.mapNotNull { icon ->
            val (cols, rows, place) = placeOf(icon) ?: return@mapNotNull null
            if (cols <= 0 || rows <= 0) return@mapNotNull null
            LandingMotion.away(cells, place, canvas.width / cols.toFloat(), canvas.height / rows.toFloat())
                ?.let { (x, y) -> Pushed(icon, x, y) }
        }.toList()

    // An icon's place on its grid; null for a widget, which stays put.
    private fun placeOf(icon: View): Triple<Int, Int, LandingMotion.Icon>? {
        val at = icon.layoutParams
        return when {
            at is WorkspaceCanvas.IconParams ->
                Triple(at.cols, at.rows, LandingMotion.Icon(at.centerX * at.cols, at.centerY * at.rows, 1f))
            at is WorkspaceCanvas.WidgetParams && icon is IconTileLayout -> Triple(
                at.cols, at.rows,
                LandingMotion.Icon(at.cellX + at.spanX / 2f, at.cellY + at.spanY / 2f, at.spanX, at.spanY)
            )
            else -> null
        }
    }

    // Not moved aside for a drag (WorkspaceDrops.previewReorder).
    private fun isAtRest(icon: View): Boolean =
        icon.translationX == 0f && icon.translationY == 0f && icon.getTag(R.id.tag_preview_base) == null
}

// The arithmetic of it, for tests.
internal object LandingMotion {
    const val MS = 180L
    const val NUDGE_DP = 5f

    // Up to this size the ring grows to 145%; round a larger item it spreads
    // as far as it does here, not across half the page.
    const val FULL_GROWTH_DP = 64f
    private const val GROWTH = 0.45f
    private const val OPACITY = 0.8f

    // Icons beside the landed cells, a little apart on half cells too.
    private const val NEAR_CELLS = 0.25f

    fun ringGrowth(spread: Float): Float = GROWTH * spread

    fun ringOpacity(spread: Float): Float = OPACITY * (1f - spread)

    // A side of the ring at growth, in px; full: FULL_GROWTH_DP in px.
    fun ringSide(side: Float, shorter: Float, growth: Float, full: Float): Float = side + growth * min(shorter, full)

    // Out and back over the way, 0 to 1.
    fun push(at: Float): Float = if (at <= 0f || at >= 1f) 0f else sin(PI * at).toFloat()

    // Its middle, in cells, and how many cells it has across and down.
    class Icon(val x: Float, val y: Float, val spanX: Float, val spanY: Float = spanX)

    // Which way an icon gives way to what landed: from the nearest point of
    // the landed cells, as a direction of length 1 on the screen. Null for one
    // that isn't next to them, or lies on them.
    fun away(landed: CellRect, icon: Icon, cellW: Float, cellH: Float): Pair<Float, Float>? {
        val halfX = icon.spanX / 2f
        val halfY = icon.spanY / 2f
        val gapX = max(landed.left - (icon.x + halfX), (icon.x - halfX) - landed.right)
        val gapY = max(landed.top - (icon.y + halfY), (icon.y - halfY) - landed.bottom)
        if (max(gapX, gapY) > NEAR_CELLS) return null
        val dx = (icon.x - icon.x.coerceIn(landed.left, landed.right)) * cellW
        val dy = (icon.y - icon.y.coerceIn(landed.top, landed.bottom)) * cellH
        val length = hypot(dx, dy)
        return if (length <= 0f) null else dx / length to dy / length
    }
}
