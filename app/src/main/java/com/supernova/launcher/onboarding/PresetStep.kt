package com.supernova.launcher.onboarding

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.theme.ActingPreset
import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.PresetPick
import com.supernova.launcher.ui.theme.PresetSampleView
import com.supernova.launcher.ui.theme.StyleConfig
import kotlin.random.Random

// Nebula: the first run's Pick a theme, the Theme page's presets: each on a
// small screen, in a row to swipe along, as the live preview over them has
// no drawer or menu to show one on.
internal object PresetStep {

    private const val WIDTH_DP = 112
    private const val TILE_DP = 190
    private const val SAMPLE_DP = 144
    private const val PAD_DP = 6

    // The row's last tile: a look nobody picked. chosen: whether it was the
    // last pick, so it and no preset shows as chosen.
    class Shuffle(val label: String, val chosen: () -> Boolean, val onPick: () -> Unit)

    fun build(
        context: Context,
        tiles: OnboardingTiles,
        prefs: LauncherPrefs,
        shuffle: Shuffle,
        onPick: (ColorPreset) -> Unit
    ): View {
        val row = LinearLayout(context)
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
        ColorPreset.entries.forEachIndexed { index, preset ->
            // None while the surfaces wear no preset: Quick start over a look
            // of the user's own.
            val isChosen = { now: LauncherPrefs -> !shuffle.chosen() && ColorPresets.of(now) == preset }
            val sample = sample(context, tiles, PresetSampleView(context, prefs, preset))
            val tile = tiles.tile(context.getString(preset.label), sample, TILE_DP, isChosen) { onPick(preset) }
            val room = LinearLayout.LayoutParams(tiles.dp(WIDTH_DP), ViewGroup.LayoutParams.MATCH_PARENT)
            if (index > 0) room.marginStart = tiles.dp(OnboardingTiles.GAP_DP)
            row.addView(tile, room)
            // Back on this step, the one picked is in view.
            if (isChosen(prefs)) scroll.post { scroll.scrollTo(tile.left - tiles.dp(WIDTH_DP) / 2, 0) }
        }
        val dice = tiles.tile(
            shuffle.label, LookSamples.shuffle(context), TILE_DP, { shuffle.chosen() },
            showLabel = false, again = true, onPick = shuffle.onPick
        )
        row.addView(dice, LinearLayout.LayoutParams(tiles.dp(WIDTH_DP), ViewGroup.LayoutParams.MATCH_PARENT).apply {
            marginStart = tiles.dp(OnboardingTiles.GAP_DP)
        })
        if (shuffle.chosen()) scroll.post { scroll.scrollTo(dice.left - tiles.dp(WIDTH_DP) / 2, 0) }
        return scroll
    }

    // Shuffle's pick: any preset, and over it what look draws for the
    // finishes that preset leaves (a shape, a finish, a grid, a lettering
    // and a colour: OnboardingChoices.shuffleWrites).
    // Nebula: the name the last page gives the look, as a string to show:
    // Shuffle after a Shuffle, else the preset. A colour or a finish picked
    // after the preset moves the look off the preset as it comes
    // (ColorPresets.of), which left the line with no name; the first run then
    // names the preset the look was set from. A Quick start over a look of
    // the user's own names one only while it is worn.
    fun pickedName(prefs: LauncherPrefs, shuffled: Boolean, rerun: Boolean): Int? {
        if (shuffled) return com.supernova.launcher.R.string.onboarding_shuffle_short
        val preset = ColorPresets.of(prefs)
            ?: if (rerun) null else ActingPreset.of(StyleConfig.decode(prefs.styleConfig))
        return preset?.label
    }

    fun shuffleWrites(
        prefs: LauncherPrefs,
        blurs: Boolean,
        random: Random,
        look: (LauncherPrefs, List<OnboardingChoices.Finish>) -> List<PrefWrite<*>>
    ): List<PrefWrite<*>> {
        val preset = PresetPick.writes(prefs, ColorPreset.entries.random(random))
        val worn = LauncherPreferences.applied(prefs, preset)
        return preset + look(worn, finishes(worn, blurs))
    }

    private fun sample(context: Context, tiles: OnboardingTiles, view: View) = FrameLayout(context).apply {
        val pad = tiles.dp(PAD_DP)
        setPadding(pad, pad, pad, 0)
        addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, tiles.dp(SAMPLE_DP)))
    }

    // The finishes offered after it. Blurred's drawer is only blurred while
    // no preset sets the drawer, but for one as frosted.
    fun finishes(
        prefs: LauncherPrefs,
        blurs: Boolean,
        tints: Boolean = OnboardingChoices.Finish.TINTS
    ): List<OnboardingChoices.Finish> {
        val worn = ColorPresets.of(prefs)?.takeIf { it.theme != null }
        val frost = worn?.let { GlassPrefs.icons(ColorPresets.onPlain(it))?.frost }
        return OnboardingChoices.Finish.offered(blurs && (worn == null || frost == BlurredFinish.FROST), tints)
    }
}
