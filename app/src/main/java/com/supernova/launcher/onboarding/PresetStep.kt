package com.supernova.launcher.onboarding

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.settings.SampleCarousel
import com.supernova.launcher.ui.theme.PresetSampleView

// Nebula: the first run's Pick a theme, the Theme page's presets, each on a
// screen of its own with the drawer and a menu on it, which the live preview
// over them has none of. In the carousel My themes has (SampleCarousel), the
// step's options made taller for it (OPTIONS_SHARE).
internal object PresetStep {

    // Of the screen's height, the options' on this step; the live preview
    // takes what is left.
    const val OPTIONS_SHARE = 0.42f
    // Under a sample: its name and the gaps around it.
    private const val LABEL_ROOM_DP = 40
    private const val PAD_DP = 6

    fun build(
        context: Context,
        tiles: OnboardingTiles,
        prefs: LauncherPrefs,
        heightPx: Int,
        onPick: (ColorPreset) -> Unit
    ): View {
        val sampleHeight = (heightPx - tiles.dp(LABEL_ROOM_DP)).coerceAtLeast(tiles.dp(LABEL_ROOM_DP))
        val chosen = ColorPresets.of(prefs) ?: ColorPreset.DEFAULT
        val views = ColorPreset.entries.map { preset ->
            val isChosen = { now: LauncherPrefs -> (ColorPresets.of(now) ?: ColorPreset.DEFAULT) == preset }
            val sample = sample(context, tiles, PresetSampleView(context, prefs, preset), sampleHeight)
            tiles.tile(context.getString(preset.label), sample, 0, isChosen) { onPick(preset) }
        }
        return RecyclerView(context).also { list ->
            SampleCarousel.attach(list, views, ColorPreset.entries.indexOf(chosen))
        }
    }

    private fun sample(context: Context, tiles: OnboardingTiles, view: View, height: Int) = FrameLayout(context).apply {
        val pad = tiles.dp(PAD_DP)
        setPadding(pad, pad, pad, 0)
        addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height))
    }

    // The finishes offered after it. Blurred's drawer is only blurred while
    // no preset sets the drawer, but for one as frosted.
    fun finishes(prefs: LauncherPrefs, blurs: Boolean): List<OnboardingChoices.Finish> {
        val look = ColorPresets.of(prefs)?.look
        return OnboardingChoices.Finish.offered(blurs && (look == null || look.icons?.frost == BlurredFinish.FROST))
    }
}
