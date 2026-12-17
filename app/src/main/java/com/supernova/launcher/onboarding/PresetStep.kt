package com.supernova.launcher.onboarding

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.PresetSampleView

// Nebula: the first run's Pick a theme, the Theme page's presets: each on a
// small screen, in a row to swipe along, as the live preview over them has
// no drawer or menu to show one on.
internal object PresetStep {

    private const val WIDTH_DP = 112
    private const val TILE_DP = 190
    private const val SAMPLE_DP = 144
    private const val PAD_DP = 6

    fun build(context: Context, tiles: OnboardingTiles, prefs: LauncherPrefs, onPick: (ColorPreset) -> Unit): View {
        val row = LinearLayout(context)
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
        ColorPreset.entries.forEachIndexed { index, preset ->
            // None while the surfaces wear no preset: Quick start over a look
            // of the user's own.
            val isChosen = { now: LauncherPrefs -> ColorPresets.of(now) == preset }
            val sample = sample(context, tiles, PresetSampleView(context, prefs, preset))
            val tile = tiles.tile(context.getString(preset.label), sample, TILE_DP, isChosen) { onPick(preset) }
            val room = LinearLayout.LayoutParams(tiles.dp(WIDTH_DP), ViewGroup.LayoutParams.MATCH_PARENT)
            if (index > 0) room.marginStart = tiles.dp(OnboardingTiles.GAP_DP)
            row.addView(tile, room)
            // Back on this step, the one picked is in view.
            if (isChosen(prefs)) scroll.post { scroll.scrollTo(tile.left - tiles.dp(WIDTH_DP) / 2, 0) }
        }
        return scroll
    }

    private fun sample(context: Context, tiles: OnboardingTiles, view: View) = FrameLayout(context).apply {
        val pad = tiles.dp(PAD_DP)
        setPadding(pad, pad, pad, 0)
        addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, tiles.dp(SAMPLE_DP)))
    }

    // The finishes offered after it. Blurred's drawer is only blurred while
    // no preset sets the drawer, but for one as frosted.
    fun finishes(prefs: LauncherPrefs, blurs: Boolean): List<OnboardingChoices.Finish> {
        val worn = ColorPresets.of(prefs)?.takeIf { it.theme != null }
        val frost = worn?.let { GlassPrefs.icons(ColorPresets.onPlain(it))?.frost }
        return OnboardingChoices.Finish.offered(blurs && (worn == null || frost == BlurredFinish.FROST))
    }
}
