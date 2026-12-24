package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.core.graphics.toColorInt
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.BlurSupport
import com.supernova.launcher.ui.LauncherViewModel

// Nebula (G4): the Feed page's background, set as a surface's is: one row
// opening the colour sheet, whose colour and opacity are the shade over the
// wallpaper (feedShadeColor, in fives as the drawer's opacity) and, where
// the phone can blur behind a window (BlurSupport), whose Blur is the page's (feedBgBlur).
internal object FeedBackground {

    fun row(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions): SettingItem =
        SettingItem.Row(
            R.string.feed_background,
            subtitle = { label(context, it) },
            onClick = {
                val prefs = viewModel.state.value.prefs
                val pick = ColorPick(
                    R.string.feed_background, prefs.feedShadeColor, Pref.FEED_SHADE_DEFAULT, Pref.FEED_SHADE_STEP
                ).apply {
                    val support = BlurSupport.of(context)
                    if (support.canBlur) {
                        blur = ColorPick.Blur(prefs.feedBgBlur, support.note) { viewModel.set(Pref.feedBgBlur, it) }
                    }
                }
                actions.pickColor(pick) { viewModel.set(Pref.feedShadeColor, it) }
            },
            look = SettingItem.RowLook(swatch = { swatch(it.feedShadeColor) })
        ).resettable(
            // Nebula: reset with the page, its colour and blur both, as the sheet sets them.
            RowReset({ a, b -> a.feedShadeColor != b.feedShadeColor || a.feedBgBlur != b.feedBgBlur }) { then ->
                viewModel.setAll(
                    listOf(
                        PrefWrite(Pref.feedShadeColor, then.feedShadeColor),
                        PrefWrite(Pref.feedBgBlur, then.feedBgBlur)
                    )
                )
            }
        ).searchableBy(R.string.feed_background_keywords)

    private fun label(context: Context, prefs: LauncherPrefs): String {
        val color = SettingsCatalogue.colorLabel(context, prefs.feedShadeColor, Pref.FEED_SHADE_DEFAULT)
        if (prefs.feedBgBlur == 0 || !BlurSupport.of(context).canBlur) return color
        return context.getString(R.string.style_glass_value, color, BackdropSettings.label(context, prefs.feedBgBlur))
    }

    private fun swatch(hex: String): Int? =
        hex.takeIf { it.isNotEmpty() }?.let { runCatching { it.toColorInt() }.getOrNull() }
}
