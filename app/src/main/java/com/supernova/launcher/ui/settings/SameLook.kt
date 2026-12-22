package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.shownAs

// Nebula: what a surface's rows say and do while it is drawn as another one,
// picked on its Same look as row (SurfaceRows.sameAs).
internal object SameLook {

    // The surface it is drawn as, null for its own look.
    fun of(prefs: LauncherPrefs, surface: SurfaceId): SurfaceId? =
        StyleConfig.decode(prefs.styleConfig).shownAs(surface)

    // "Same look as Dock", null for a look of its own.
    fun text(context: Context, prefs: LauncherPrefs, surface: SurfaceId): String? = of(prefs, surface)?.let {
        context.getString(R.string.surface_same_look, context.getString(EnumLabels.of(it)))
    }
}

// Nebula: a row for a part the surface then takes from the other one: what
// it sets is kept, but not drawn, so it is greyed and a tap leads to the row
// that picks the other. Not with a group: that is the Theme page's, whose
// general style is never another's.
internal fun <T : SettingItem> T.unlessSameLook(surface: SurfaceId, group: SurfaceGroup? = null): T = apply {
    if (group == null) waitsOn(SameAsTitles.of(surface)) { SameLook.of(it, surface) != null }
}
