package com.supernova.launcher.ui.settings

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.MaterialColors
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ViewSettingNestPillBinding
import com.supernova.launcher.ui.theme.ContrastRatio

// Nebula: how many rows a tap on a switch brings: those shown under it, but
// for the ones a closed switch among them keeps away in its turn, and counts
// on its own pill (Icon labels over Custom labels over its four). A label
// over some of them is no row to set. folds: the row is such a switch, closed.
internal fun rowsOpened(
    rows: List<SettingItem>,
    shown: (SettingItem) -> Boolean,
    folds: (SettingItem) -> Boolean
): Int {
    var folded = Int.MAX_VALUE
    return rows.count { row ->
        val away = row.nestLevel > folded
        if (!away) folded = if (shown(row) && folds(row)) row.nestLevel else Int.MAX_VALUE
        !away && shown(row) && !(row is SettingItem.Row && row.look.label)
    }
}

// Nebula: what says rows are folded away under a row, wherever Settings folds
// some: a switch, a row or a kind's row with rows nested under it, a group
// that opens (Accordion), the Label card, the colour picker's gradient
// settings. A pill with how many rows its tap brings and the chevron
// (view_setting_nest_pill.xml). Closed, the pill is a tint of the accent;
// open, the accent whole with the chevron alone, turned (ChevronTurn).
// On a switch row a hairline splits the row: the pill before it, which the
// row's own tap opens, and after it the switch, which only switches.
internal object NestPill {

    // The closed pill's share of the accent, of 255.
    const val CLOSED_ALPHA = 56

    // What the pill reads closed: "4 options".
    fun label(view: View, count: Int): String =
        view.resources.getQuantityString(R.plurals.setting_nest_options, count, count)

    // The chevron on the open pill: black or white, whichever stands
    // further from the accent (the theme's on-accent was white on a pale one).
    fun inkOn(accent: Int): Int = ContrastRatio.stronger(accent)

    // visibility: the pill's, as the chevron's was (GONE with no rows under
    // the row, INVISIBLE while none of them shows). closedInk: the colour of
    // the text it stands among, for what the closed pill reads.
    fun bind(
        pill: ViewSettingNestPillBinding,
        visibility: Int,
        count: Int,
        open: Boolean,
        closedInk: Int = pill.root.context.getColor(R.color.settingsText)
    ) {
        pill.root.visibility = visibility
        if (visibility != View.VISIBLE) return
        val accent = MaterialColors.getColor(pill.root, androidx.appcompat.R.attr.colorControlActivated)
        val ink = if (open) inkOn(accent) else closedInk
        (pill.root.background.mutate() as? GradientDrawable)
            ?.setColor(if (open) accent else ColorUtils.setAlphaComponent(accent, CLOSED_ALPHA))
        pill.nestChevron.imageTintList = ColorStateList.valueOf(ink)
        pill.nestCount.setTextColor(ink)
        pill.nestCount.text = label(pill.root, count)
        pill.nestCount.visibility = if (open) View.GONE else View.VISIBLE
    }
}
