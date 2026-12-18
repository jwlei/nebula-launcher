package com.supernova.launcher.ui.settings

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.doOnLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.ui.dp
import kotlin.math.abs

// Nebula: looks to pick from, one large tile at a time in a row that settles
// with a tile in the middle, its neighbours' edges showing at the sides:
// My themes (SampleSheet.showCarousel) and the first run's Pick a theme
// (onboarding/PresetStep). The tiles are the caller's.
object SampleCarousel {

    // Of the row's width, a tile.
    const val PAGE_SHARE = 0.72f
    private const val GAP_DP = 8

    // start: the tile it opens on, the one chosen.
    fun attach(list: RecyclerView, tiles: List<View>, start: Int, pageShare: Float = PAGE_SHARE) {
        val pageWidth = { (list.width * pageShare).toInt() }
        list.clipToPadding = false
        list.overScrollMode = View.OVER_SCROLL_NEVER
        val manager = LinearLayoutManager(list.context, LinearLayoutManager.HORIZONTAL, false)
        list.layoutManager = manager
        list.adapter = TileAdapter(tiles, pageWidth)
        PagerSnapHelper().attachToRecyclerView(list)
        // Side padding as wide as the space beside a centred tile, so the
        // first and last centre too; known once the row has its width.
        list.doOnLayout {
            val side = (list.width - pageWidth()) / 2
            list.setPaddingRelative(side, 0, side, 0)
            manager.scrollToPositionWithOffset(start.coerceIn(0, (tiles.size - 1).coerceAtLeast(0)), 0)
        }
    }

    // The tile in the middle of the row now, or NO_POSITION before any shows.
    fun centred(list: RecyclerView): Int = (0 until list.childCount).map(list::getChildAt)
        .minByOrNull { abs(middleOf(it) - list.width / 2) }
        ?.let(list::getChildAdapterPosition) ?: RecyclerView.NO_POSITION

    // Tells of the tile in the middle each time the row comes to rest.
    fun onSettled(list: RecyclerView, settled: (Int) -> Unit) {
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) settled(centred(recyclerView))
            }
        })
    }

    // Brings a tile in view to the middle, as a swipe to it would.
    fun centre(list: RecyclerView, position: Int) {
        (0 until list.childCount).map(list::getChildAt)
            .firstOrNull { list.getChildAdapterPosition(it) == position }
            ?.let { list.smoothScrollBy(middleOf(it) - list.width / 2, 0) }
    }

    private fun middleOf(view: View) = (view.left + view.right) / 2

    // Tiles built once; a holder only lends one its frame.
    private class TileAdapter(private val tiles: List<View>, private val width: () -> Int) :
        RecyclerView.Adapter<TileAdapter.Holder>() {

        class Holder(val frame: FrameLayout) : RecyclerView.ViewHolder(frame)

        override fun getItemCount() = tiles.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
            FrameLayout(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(width(), ViewGroup.LayoutParams.MATCH_PARENT)
                val gap = parent.context.dp(GAP_DP)
                setPadding(gap, 0, gap, 0)
            }
        )

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val tile = tiles[position]
            holder.frame.removeAllViews()
            (tile.parent as? ViewGroup)?.removeView(tile)
            holder.frame.addView(
                tile,
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            )
        }
    }
}
