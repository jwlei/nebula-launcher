package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.core.graphics.toColorInt
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.ui.BlurSupport
import com.jwlei.nebula.ui.LauncherViewModel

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
                    R.string.feed_background, prefs.feed.feedShadeColor, Pref.FEED_SHADE_DEFAULT, Pref.FEED_SHADE_STEP
                ).apply {
                    val support = BlurSupport.of(context)
                    if (support.canBlur) {
                        blur = ColorPick.Blur(prefs.feed.feedBgBlur, support.note) {
                            viewModel.set(Pref.feedBgBlur, it)
                        }
                    }
                }
                actions.pickColor(pick) { viewModel.set(Pref.feedShadeColor, it) }
            },
            look = SettingItem.RowLook(swatch = { swatch(it.feed.feedShadeColor) })
        ).resettable(
            // Nebula: reset with the page, its colour and blur both, as the sheet sets them.
            RowReset(
                { a, b -> a.feed.feedShadeColor != b.feed.feedShadeColor || a.feed.feedBgBlur != b.feed.feedBgBlur }
            ) { then ->
                viewModel.setAll(
                    listOf(
                        PrefWrite(Pref.feedShadeColor, then.feed.feedShadeColor),
                        PrefWrite(Pref.feedBgBlur, then.feed.feedBgBlur)
                    )
                )
            }
        ).searchableBy(R.string.feed_background_keywords)

    private fun label(context: Context, prefs: LauncherPrefs): String {
        val color = SettingsCatalogue.colorLabel(context, prefs.feed.feedShadeColor, Pref.FEED_SHADE_DEFAULT)
        if (prefs.feed.feedBgBlur == 0 || !BlurSupport.of(context).canBlur) return color
        return context.getString(
            R.string.style_glass_value, color, BackdropSettings.label(context, prefs.feed.feedBgBlur)
        )
    }

    private fun swatch(hex: String): Int? =
        hex.takeIf { it.isNotEmpty() }?.let { runCatching { it.toColorInt() }.getOrNull() }
}
