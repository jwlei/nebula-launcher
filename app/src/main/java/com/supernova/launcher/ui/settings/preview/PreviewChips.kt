package com.supernova.launcher.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp

// Nebula: the two chips over a preview that shows one of two states (Search
// by index's Index list and App list, the search window empty and typing),
// in the surface's own text colour as they stand on it. second: whether
// the second state is picked.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class PreviewChips(
    context: Context,
    private val textColor: Int,
    labels: Pair<Int, Int>,
    private val onPick: (second: Boolean) -> Unit
) : LinearLayout(context) {

    private val firstChip = chip(labels.first, second = false)
    private val secondChip = chip(labels.second, second = true)

    init {
        // The preview's pin is at the other end.
        setPadding(context.dp(SIDE_DP), context.dp(TOP_DP), context.dp(SIDE_DP), 0)
        addView(firstChip)
        addView(secondChip)
    }

    fun show(second: Boolean) {
        wear(firstChip, picked = !second)
        wear(secondChip, picked = second)
    }

    private fun chip(label: Int, second: Boolean): TextView =
        (LayoutInflater.from(context).inflate(R.layout.item_group_chip, this, false) as TextView).apply {
            setText(label)
            setOnClickListener { onPick(second) }
        }

    private fun wear(chip: TextView, picked: Boolean) {
        chip.isSelected = picked
        chip.setTextColor(textColor)
        chip.backgroundTintList =
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(textColor, if (picked) PICKED_ALPHA else REST_ALPHA))
    }

    private companion object {
        const val SIDE_DP = 12
        const val TOP_DP = 10
        const val PICKED_ALPHA = 0x40
        const val REST_ALPHA = 0x12
    }
}
