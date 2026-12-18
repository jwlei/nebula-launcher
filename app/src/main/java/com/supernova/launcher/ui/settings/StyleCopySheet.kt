package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSamplePlace
import com.supernova.launcher.ui.theme.SurfaceSampleView
import kotlin.math.roundToInt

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
        val alpha = (look.opacity * OPAQUE / FULL_PERCENT).roundToInt()
        val worn = ResolvedSurface(
            ColorUtils.setAlphaComponent(look.drawn.surface, alpha), look.drawn.text, look.drawn.accent,
            cornerRadiiDp = null, outline = Styles.resolve(context, prefs).of(surface).outline
        )
        return SurfaceSampleView(context, surface, worn, look.blur)
    }

    private companion object {
        const val COLUMNS = 2
        const val OPAQUE = 255
        const val FULL_PERCENT = 100f
    }
}
