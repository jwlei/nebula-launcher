package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.core.graphics.ColorUtils
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.PickerLook
import com.jwlei.nebula.ui.theme.ResolvedSurface
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSamplePlace
import com.jwlei.nebula.ui.theme.SurfaceSampleView

// Nebula: Copy from in the colour sheet: the surface being edited, drawn in
// each look there is to copy (StyleCopy). A tap puts that one on it; the
// colour sheet's Revert takes it off.
class StyleCopySheet(
    private val context: Context,
    private val prefs: LauncherPrefs,
    private val surface: SurfaceId,
    private val group: SurfaceGroup?,
    // Nebula: offer the surface itself too (one folder copying the Folder style).
    private val keepSelf: Boolean = false
) {

    fun show(onPick: (StyleCopy.Look) -> Unit) {
        val samples = StyleCopy.offers(context, prefs, surface, group, keepSelf).map { offer ->
            SampleSheet.Sample(offer.names.joinToString(", "), sample(offer.look)) { onPick(offer.look) }
        }
        SampleSheet(PickerLook.of(context, prefs), COLUMNS, SurfaceSamplePlace.HEIGHT_DP)
            .show(context.getString(R.string.style_copy), context.getString(R.string.style_copy_about), samples)
    }

    // The look on this surface, whose border it keeps.
    private fun sample(look: StyleCopy.Look): SurfaceSampleView {
        val worn = ResolvedSurface(
            ColorUtils.setAlphaComponent(look.drawn.surface, ColorSheet.alpha(look.opacity)),
            look.drawn.text, look.drawn.accent,
            cornerRadiiDp = null, outline = Styles.resolve(context, prefs).of(surface).outline
        )
        return SurfaceSampleView(context, surface, worn, look.blur)
    }

    private companion object {
        const val COLUMNS = 2
    }
}
