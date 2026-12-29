package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.backdrop.BackdropStrength
import com.jwlei.nebula.ui.theme.MaterialOverrides
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceStyle
import com.jwlei.nebula.ui.theme.ThemeDefaults
import com.jwlei.nebula.ui.theme.colors

// Nebula: the resets of the rows that open a colour sheet of a style no switch
// turns on: a kind's on the Theme page, the home screen's tint and Settings'
// own. (A surface's own sheet goes back with its Custom style switch.) Without
// one, a changed style was on no list of changes, and its page's reset left it.
internal object ColorResets {

    // Back to the preset's, or Nebula's own (ThemeDefaults). The border has
    // rows of its own, and the corners are the surfaces' shape.
    fun kind(viewModel: LauncherViewModel, group: SurfaceGroup): RowReset =
        RowReset({ a, b -> kindOf(a, group) != kindOf(b, group) }, ThemeDefaults::onto) { then ->
            viewModel.editStyle {
                MaterialOverrides.withEditedGeneral(
                    this, group, recolored(MaterialOverrides.editedGeneral(this, group), general(then, group))
                )
            }
        }

    // With the blur, where that is a pref of its own (the home screen's).
    fun surface(viewModel: LauncherViewModel, surface: SurfaceId): RowReset =
        RowReset(
            { a, b -> sheetOf(a, surface) != sheetOf(b, surface) }, { now, fresh -> onto(now, fresh, surface) }
        ) { then ->
            val style = MaterialOverrides.edited(config(then), surface)
            val now = MaterialOverrides.withEdited(config(viewModel.state.value.prefs), surface, style)
            viewModel.setAll(
                listOfNotNull(
                    PrefWrite(Pref.styleConfig, now.encode()),
                    BackdropStrength.pref(surface)?.let { PrefWrite(it, BackdropStrength.of(then, surface)) }
                )
            )
        }

    // The blur as the theme has it too, which its styles don't hold.
    internal fun onto(now: LauncherPrefs, fresh: LauncherPrefs, surface: SurfaceId): LauncherPrefs {
        val styled = ThemeDefaults.onto(now, fresh)
        if (BackdropStrength.pref(surface) == null) return styled
        return BackdropStrength.shown(styled, surface, ThemeDefaults.blur(config(now), surface))
    }

    // What the kind's sheet sets.
    internal fun kindOf(prefs: LauncherPrefs, group: SurfaceGroup): SurfaceStyle =
        recolored(SurfaceStyle(), general(prefs, group))

    internal fun sheetOf(prefs: LauncherPrefs, surface: SurfaceId): Pair<SurfaceStyle, Int> =
        MaterialOverrides.edited(config(prefs), surface) to BackdropStrength.of(prefs, surface)

    // from's colours, opacity and blur, on the corners and the border style has.
    internal fun recolored(style: SurfaceStyle, from: SurfaceStyle): SurfaceStyle {
        val nightBorder = if (style.night == null) style.borderColor else style.night.borderColor
        val byNight = (from.night ?: from.colors()).copy(borderColor = nightBorder)
        val byDay = from.colors().copy(borderColor = style.borderColor)
        return from.copy(
            cornerRadii = style.cornerRadii,
            borderWidth = style.borderWidth, borderColor = style.borderColor,
            borderSides = style.borderSides, borderType = style.borderType,
            night = byNight.takeIf { it != byDay }
        )
    }

    private fun general(prefs: LauncherPrefs, group: SurfaceGroup) =
        MaterialOverrides.editedGeneral(config(prefs), group)

    private fun config(prefs: LauncherPrefs) = StyleConfig.decode(prefs.colors.styleConfig)
}
