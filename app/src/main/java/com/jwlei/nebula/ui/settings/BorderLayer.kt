package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.theme.BorderPart
import com.jwlei.nebula.ui.theme.OwnBorder
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceStyle
import com.jwlei.nebula.ui.theme.ThemeDefaults
import com.jwlei.nebula.ui.theme.borderOf
import com.jwlei.nebula.ui.theme.withBorder

// Nebula: a surface's border rows (BorderSettings) while it follows another
// style: they set its own border (OwnBorder), drawn over the colours it
// follows, without Custom style. A part not set is the followed border's, and
// a row's reset takes its part back to that. With Custom style on they set its
// style, and on the Theme page (group) the kind's.
internal object BorderLayer {

    fun following(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): Boolean =
        group == null && !StyleConfig.decode(prefs.colors.styleConfig).isOwn(surface)

    fun edit(viewModel: LauncherViewModel, surface: SurfaceId, change: StyleConfig.(OwnBorder) -> OwnBorder) =
        viewModel.editStyle { withBorder(surface, change(borderOf(surface) ?: OwnBorder.NONE)) }

    // The reset of one part of the border in the style the rows set, to the
    // theme's: part reads it, and put copies it from the snapshot's style.
    fun <T> partReset(
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        group: SurfaceGroup?,
        part: (SurfaceStyle) -> T,
        put: (style: SurfaceStyle, then: SurfaceStyle) -> SurfaceStyle
    ): RowReset = RowReset(
        { a, b ->
            part(BorderSettings.styleOf(a, surface, group)) != part(BorderSettings.styleOf(b, surface, group))
        },
        ThemeDefaults::onto
    ) { then ->
        BorderSettings.edit(viewModel, surface, group, { it }) { put(it, BorderSettings.styleOf(then, surface, group)) }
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
        StyleConfig.decode(prefs.colors.styleConfig).borderOf(surface)
}
