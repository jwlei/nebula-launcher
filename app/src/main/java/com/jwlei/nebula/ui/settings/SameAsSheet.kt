package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.ui.PickerLook
import com.jwlei.nebula.ui.backdrop.BackdropStrength
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSamplePlace
import com.jwlei.nebula.ui.theme.SurfaceSampleView
import com.jwlei.nebula.ui.theme.ThemeDefaults
import com.jwlei.nebula.ui.theme.leadsTo
import com.jwlei.nebula.ui.theme.shownAs

// Nebula: Same look as, a page of previews: the surface in its own style,
// then in each other surface's look as drawn now, but one that would come
// round to it. A tap picks one (null: its own style).
class SameAsSheet(private val context: Context, private val prefs: LauncherPrefs, private val surface: SurfaceId) {

    fun show(onPick: (SurfaceId?) -> Unit) {
        val config = StyleConfig.decode(prefs.colors.styleConfig)
        val picked = config.shownAs(surface)
        val drawn = Styles.resolve(context, prefs)
        // Its own, as it is drawn with no surface picked.
        val alone = prefs.withColors { copy(styleConfig = config.copy(sameAs = config.sameAs - surface).encode()) }
        val ownView = SurfaceSampleView(
            context, surface, Styles.resolve(context, alone).of(surface), BackdropStrength.of(alone, surface)
        )
        val ownName = context.getString(R.string.own_style_switch)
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
