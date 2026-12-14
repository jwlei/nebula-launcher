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

// Nebula: the two chips over Search by index's preview, Index list and App
// list, in the surface's own text colour as they stand on it.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class IndexPreviewChips(
    context: Context,
    private val textColor: Int,
    private val onPick: (apps: Boolean) -> Unit
) : LinearLayout(context) {

    private val letters = chip(R.string.index_preview_letters, apps = false)
    private val apps = chip(R.string.index_preview_apps, apps = true)

    init {
        // The preview's pin is at the other end.
        setPadding(context.dp(SIDE_DP), context.dp(TOP_DP), context.dp(SIDE_DP), 0)
        addView(letters)
        addView(apps)
    }

    fun show(showsApps: Boolean) {
        wear(letters, picked = !showsApps)
        wear(apps, picked = showsApps)
    }

    private fun chip(label: Int, apps: Boolean): TextView =
        (LayoutInflater.from(context).inflate(R.layout.item_group_chip, this, false) as TextView).apply {
            setText(label)
            setOnClickListener { onPick(apps) }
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
