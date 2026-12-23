package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.BorderPart
import com.supernova.launcher.ui.theme.OwnBorder
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.ThemeDefaults
import com.supernova.launcher.ui.theme.borderOf
import com.supernova.launcher.ui.theme.withBorder

// Nebula: a surface's border rows (BorderSettings) while it follows another
// style: they set its own border (OwnBorder), drawn over the colours it
// follows, without Custom style. A part not set is the followed border's, and
// a row's reset takes its part back to that. With Custom style on they set its
// style, as before, and on the Theme page (group) the kind's.
internal object BorderLayer {

    fun following(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): Boolean =
        group == null && !StyleConfig.decode(prefs.styleConfig).isOwn(surface)

    fun edit(viewModel: LauncherViewModel, surface: SurfaceId, change: StyleConfig.(OwnBorder) -> OwnBorder) {
        val config = StyleConfig.decode(viewModel.state.value.prefs.styleConfig)
        val changed = config.withBorder(surface, config.change(config.borderOf(surface) ?: OwnBorder.NONE))
        viewModel.set(Pref.styleConfig, changed.encode())
    }

    // The row's reset: while the surface follows, its part of the border
    // back to the snapshot's (none set in a theme's: the followed border
    // again); else the row's own reset, if it has one.
    fun <T : SettingItem> T.layered(
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        group: SurfaceGroup?,
        part: BorderPart
    ): T = apply {
        if (group != null) return@apply
        val own = reset
        resettable(
            RowReset(
                differs = { now, then ->
                    if (following(now, surface, null)) {
                        part.of(partsOf(now, surface)) != part.of(partsOf(then, surface))
                    } else {
                        own?.differs?.invoke(now, then) == true
                    }
                },
                default = own?.default ?: ThemeDefaults::onto,
                apply = { then ->
                    if (following(viewModel.state.value.prefs, surface, null)) {
                        edit(viewModel, surface) { part.copied(it, partsOf(then, surface)) }
                    } else {
                        own?.apply?.invoke(then)
                    }
                }
            )
        )
    }

    // Under the switch while the surface follows: Set here once any part
    // is its own, else whose border it shows. With Custom style on, the
    // surface it is drawn as, if any (Same look as).
    fun note(context: Context, prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): String? {
        val followed = SurfaceRows.followedLabel(surface)?.takeIf { following(prefs, surface, group) }
        return when {
            followed == null -> if (group == null) SameLook.text(context, prefs, surface) else null
            partsOf(prefs, surface) != null -> context.getString(R.string.surface_own_style_on)
            else -> context.getString(R.string.general_follows, context.getString(followed))
        }
    }

    private fun partsOf(prefs: LauncherPrefs, surface: SurfaceId): OwnBorder? =
        StyleConfig.decode(prefs.styleConfig).borderOf(surface)
}
