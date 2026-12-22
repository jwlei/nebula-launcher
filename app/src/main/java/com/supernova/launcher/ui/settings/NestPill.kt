package com.supernova.launcher.ui.settings

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.MaterialColors
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ItemSettingToggleBinding

// Nebula: how many rows a tap on a switch brings: those shown under it, but
// for the ones a closed switch among them keeps away in its turn, and counts
// on its own pill (Icon labels over Custom labels over its four). folds: the
// row is such a switch, closed.
internal fun rowsOpened(
    rows: List<SettingItem>,
    shown: (SettingItem) -> Boolean,
    folds: (SettingItem) -> Boolean
): Int {
    var folded = Int.MAX_VALUE
    return rows.count { row ->
        val away = row.nestLevel > folded
        if (!away) folded = if (shown(row) && folds(row)) row.nestLevel else Int.MAX_VALUE
        !away && shown(row)
    }
}

// Nebula: what says a switch row has rows under it. The row is split by a
// hairline: before it a pill with how many rows its tap brings and the
// chevron, which the row's own tap opens; after it the switch, which only switches.
// Closed, the pill is a tint of the accent; open, the accent whole with the
// chevron alone, turned (ChevronTurn).
internal object NestPill {

    // The closed pill's share of the accent, of 255.
    const val CLOSED_ALPHA = 56

    // What the pill reads closed: "4 options".
    fun label(view: View, count: Int): String =
        view.resources.getQuantityString(R.plurals.setting_nest_options, count, count)

    // The chevron on the open pill: black or white, whichever stands
    // further from the accent (the theme's on-accent was white on a pale one).
    fun inkOn(accent: Int): Int {
        val solid = ColorUtils.setAlphaComponent(accent, OPAQUE)
        val onBlack = ColorUtils.calculateContrast(Color.BLACK, solid)
        val onWhite = ColorUtils.calculateContrast(Color.WHITE, solid)
        return if (onBlack >= onWhite) Color.BLACK else Color.WHITE
    }

    private const val OPAQUE = 255

    // visibility: the pill's and the hairline's, as the chevron's was (GONE
    // with no rows under the switch, INVISIBLE while none of them shows).
    fun bind(binding: ItemSettingToggleBinding, visibility: Int, count: Int, open: Boolean) {
        binding.settingNest.visibility = visibility
        binding.settingNestDivider.visibility = visibility
        if (visibility != View.VISIBLE) return
        val accent = MaterialColors.getColor(binding.root, androidx.appcompat.R.attr.colorControlActivated)
        val ink = if (open) inkOn(accent) else binding.root.context.getColor(R.color.settingsText)
        (binding.settingNest.background.mutate() as? GradientDrawable)
            ?.setColor(if (open) accent else ColorUtils.setAlphaComponent(accent, CLOSED_ALPHA))
        binding.settingChevron.imageTintList = ColorStateList.valueOf(ink)
        binding.settingNestCount.setTextColor(ink)
        binding.settingNestCount.text = label(binding.root, count)
        binding.settingNestCount.visibility = if (open) View.GONE else View.VISIBLE
    }
}
