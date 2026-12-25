package com.supernova.launcher.ui.settings

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.databinding.ItemPictureChoiceBinding
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.SpokenRole
import com.supernova.launcher.ui.dp
import kotlinx.coroutines.Job

// Nebula: the tiles of a choice picked by its looks (PictureChoicePage): the
// picture on a plate, its name under it, and a ring round the one in force.
// To a screen reader each is a button with its name.
internal class PictureTiles(
    private val look: PickerLook,
    private val choice: Choice,
    private val painter: PicturePainter,
    private val onPick: (Int) -> Unit
) : RecyclerView.Adapter<PictureTiles.Tile>() {

    class Tile(val binding: ItemPictureChoiceBinding) : RecyclerView.ViewHolder(binding.root) {
        var painting: Job? = null
    }

    override fun getItemCount(): Int = choice.labels.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Tile {
        val binding = ItemPictureChoiceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        val ink = ColorStateList.valueOf(ColorUtils.setAlphaComponent(look.ink, PRESS_ALPHA))
        binding.root.background = plate()
        binding.root.foreground = RippleDrawable(ink, null, look.plate(Color.WHITE, RADIUS_DP))
        SpokenRole.button(binding.root)
        // The text's colour, faint: a folder's see-through plate shows on it,
        // whatever the page's colour.
        binding.pictureChoiceImage.background =
            look.plate(ColorUtils.setAlphaComponent(look.ink, BACKING_ALPHA), BACKING_RADIUS_DP)
        binding.pictureChoiceName.setTextColor(look.ink)
        return Tile(binding)
    }

    override fun onBindViewHolder(holder: Tile, position: Int) {
        val label = choice.labels[position]
        holder.binding.pictureChoiceName.text = label
        holder.binding.root.contentDescription = label
        holder.binding.root.isSelected = position == choice.selected
        holder.binding.root.setOnClickListener { onPick(position) }
        holder.painting?.cancel()
        holder.painting = painter.into(holder.binding.pictureChoiceImage, position)
    }

    override fun onViewRecycled(holder: Tile) {
        holder.painting?.cancel()
        holder.painting = null
    }

    // Ringed in the accent where it is the one in force, in the text's colour
    // under a keyboard's or a remote's focus.
    private fun plate(): Drawable = StateListDrawable().apply {
        val focused = android.R.attr.state_focused
        val selected = android.R.attr.state_selected
        addState(intArrayOf(focused, selected), ring(look.tinted, look.ink))
        addState(intArrayOf(focused), ring(Color.TRANSPARENT, look.ink))
        addState(intArrayOf(selected), ring(look.tinted, look.accent))
    }

    private fun ring(fill: Int, color: Int) =
        look.plate(fill, RADIUS_DP).apply { setStroke(look.context.dp(RING_DP), color) }

    companion object {
        const val MIN_COLUMNS = 3

        // Three across on a phone, more where each still has a phone's room.
        fun columns(widthDp: Int): Int = (widthDp / TILE_DP).coerceAtLeast(MIN_COLUMNS)

        private const val TILE_DP = 120
        private const val RADIUS_DP = 18
        private const val BACKING_RADIUS_DP = 14
        private const val RING_DP = 2
        private const val BACKING_ALPHA = 0x33
        private const val PRESS_ALPHA = 0x1F
    }
}
