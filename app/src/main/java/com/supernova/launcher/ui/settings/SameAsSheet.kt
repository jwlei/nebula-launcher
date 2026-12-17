package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSamplePlace
import com.supernova.launcher.ui.theme.SurfaceSampleView
import com.supernova.launcher.ui.theme.ThemeDefaults
import com.supernova.launcher.ui.theme.leadsTo
import com.supernova.launcher.ui.theme.shownAs

// Nebula: Same look as, a page of previews: the surface in its own style,
// then in each other surface's look as drawn now, but one that would come
// round to it. A tap picks one (null: its own style).
class SameAsSheet(private val context: Context, private val prefs: LauncherPrefs, private val surface: SurfaceId) {

    fun show(onPick: (SurfaceId?) -> Unit) {
        val config = StyleConfig.decode(prefs.styleConfig)
        val picked = config.shownAs(surface)
        val drawn = Styles.resolve(context, prefs)
        // Its own, as it is drawn with no surface picked.
        val alone = prefs.copy(styleConfig = config.copy(sameAs = config.sameAs - surface).encode())
        val ownView = SurfaceSampleView(
            context, surface, Styles.resolve(context, alone).of(surface), BackdropStrength.of(alone, surface)
        )
        val ownName = context.getString(R.string.surface_same_as_none)
        val own = SampleSheet.Sample(ownName, ownView, chosen = picked == null) { onPick(null) }
        val others = SurfaceId.entries
            .filter { it != surface && ThemeDefaults.isThemed(it) && !config.leadsTo(it, surface) }
            .map { other ->
                SampleSheet.Sample(
                    context.getString(EnumLabels.of(other)),
                    SurfaceSampleView(context, surface, drawn.of(other), BackdropStrength.of(prefs, other)),
                    chosen = picked == other
                ) { onPick(other) }
            }
        SampleSheet(PickerLook.of(context, prefs), COLUMNS, SurfaceSamplePlace.HEIGHT_DP).show(
            context.getString(R.string.surface_same_as_row),
            context.getString(R.string.surface_same_as_about),
            listOf(own) + others,
            fullPage = true
        )
    }

    private companion object {
        const val COLUMNS = 2
    }
}
