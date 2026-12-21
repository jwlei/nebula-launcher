package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder

// Nebula: Copy from in a border colour's sheet: the border colours drawn
// now, in this mode, each once, with the names of all that wear it. A
// copy, not a link, as the Style sheet's (StyleCopy).
object BorderCopy {

    class Offer(val names: List<String>, val color: Int) {
        // As a border colour is stored.
        val value: String get() = HexColor.format(color)
    }

    // A surface with a line round it; one that fades has no colour to copy.
    fun offers(context: Context, prefs: LauncherPrefs): List<Offer> {
        val resolved = Styles.resolve(context, prefs)
        val drawn = SurfaceBorder.SURFACES.mapNotNull { id ->
            resolved.of(id).outline.takeIf { it.widthDp > 0 && !it.fades }?.let { id to it.color }
        }
        return merged(drawn.map { (id, color) -> context.getString(EnumLabels.of(id)) to color })
    }

    // Those of one colour as one offer, in the order they came.
    internal fun merged(named: List<Pair<String, Int>>): List<Offer> =
        named.groupBy({ it.second }, { it.first }).map { (color, names) -> Offer(names, color) }

    // The choice to pick one from, its colour as each one's dot.
    fun choice(context: Context, offers: List<Offer>, put: (String) -> Unit): Choice = Choice(
        R.string.style_copy,
        offers.map { offer ->
            offer.names.joinToString(", ") + context.getString(R.string.separator) +
                SettingsCatalogue.colorLabel(context, offer.value, offer.color)
        },
        selected = -1,
        onPick = { put(offers[it].value) },
        swatches = offers.map { it.color }
    )
}
