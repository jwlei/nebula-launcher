package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.ShadowCast
import com.supernova.launcher.ui.theme.ShadowDirection
import com.supernova.launcher.ui.theme.ShadowPart
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShadow
import com.supernova.launcher.ui.theme.SurfaceShadows
import com.supernova.launcher.ui.theme.ThemeDefaults
import com.supernova.launcher.ui.theme.directed
import com.supernova.launcher.ui.theme.shadowOf
import com.supernova.launcher.ui.theme.shadowSwitched
import com.supernova.launcher.ui.theme.withShadow
import com.supernova.launcher.widget.WidgetShadow

// Nebula: the rows for a surface's own shadow (SurfaceShadow) on its page,
// a group of the template's (SurfaceTemplate.shadow): a switch, with the
// shadow's colour (the colour sheet every surface's colour row opens, its
// opacity how dark), its strength and the way it falls folded under it while it is on. Kept in
// StyleConfig.shadows, so they work whether the surface has its own style or
// follows one, as the border rows do; each row's reset takes its part back
// to the surface's default.
internal class ShadowRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val pickChoice: (Choice) -> Unit
) {

    // hidden: why the surface has nothing to cast a shadow from now (no
    // background, a see-through bar), which hides the whole group.
    fun rows(
        surface: SurfaceId,
        color: BorderSettings.ColorRow,
        hidden: (LauncherPrefs) -> SettingItem.HiddenBy? = { null }
    ): List<SettingItem> {
        require(surface in SurfaceShadows.SURFACES) { "No shadow for $surface" }
        val off: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
            SettingItem.HiddenBy(shadowTitle(surface), SettingItem.HiddenBy.Needs.ON)
                .takeIf { cast(prefs, surface) == null }
        }
        // A faded border leaves no edge to cast one from (BackdropDrawable).
        val gone: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
            hidden(prefs) ?: SettingItem.HiddenBy(R.string.border_type, SettingItem.HiddenBy.Needs.OTHER).takeIf {
                SurfaceBorder.fades(surface, StyleConfig.decode(prefs.styleConfig).effective(surface))
            }
        }
        return listOf(
            toggle(surface).hiddenWhen(gone),
            colorRow(surface, color).hiddenWhen(gone).hiddenWhen(off).nested(),
            strength(surface).hiddenWhen(gone).hiddenWhen(off).nested(),
            direction(surface).hiddenWhen(gone).hiddenWhen(off).nested()
        )
    }

    private fun toggle(surface: SurfaceId): SettingItem = SettingItem.Toggle(
        shadowTitle(surface),
        get = { cast(it, surface) != null },
        set = { on ->
            val prefs = viewModel.state.value.prefs
            edit(surface) { shadowSwitched(surface, on) { SurfaceShadows.builtIn(prefs, it) } }
        }
    ).layered(surface, ShadowPart.ON)

    // Default: the widget shadows' dark grey, as drawn with none picked.
    private fun colorRow(surface: SurfaceId, color: BorderSettings.ColorRow): SettingItem = color.build(
        R.string.widget_look_shadow_color,
        { layer(it, surface)?.color.orEmpty() },
        WidgetShadow().argb()
    ) { hex -> edit(surface) { it.copy(color = hex.ifEmpty { null }) } }.layered(surface, ShadowPart.COLOR)

    private fun strength(surface: SurfaceId): SettingItem = SettingItem.Slider(
        R.string.label_shadow_strength, min = 1, max = WidgetShadow.MAX,
        get = { cast(it, surface)?.look?.strength ?: SurfaceShadows.defaultStrength(surface) },
        set = { v -> edit(surface) { it.copy(strength = v) } },
        display = { context.getString(R.string.opacity_percent, it) },
        preview = { prefs, v -> withStrength(prefs, surface, v) }
    ).layered(surface, ShadowPart.STRENGTH)

    // The way it falls: down as a lift's does, to a side or a corner, or
    // the same all round. Picked on a 3 by 3 grid that draws each way
    // (CompassSheet).
    private fun direction(surface: SurfaceId): SettingItem = SettingItem.Row(
        R.string.shadow_direction,
        subtitle = { context.getString(directionLabel(cast(it, surface)?.direction ?: ShadowDirection.DOWN)) },
        onClick = {
            val ways = ShadowDirection.COMPASS
            pickChoice(
                Choice(
                    R.string.shadow_direction,
                    ways.map { context.getString(directionLabel(it)) },
                    ways.indexOf(cast(viewModel.state.value.prefs, surface)?.direction ?: ShadowDirection.DOWN),
                    onPick = { index -> edit(surface) { directed(surface, it, ways[index]) } }
                ).apply { compass = true }
            )
        }
    ).layered(surface, ShadowPart.DIRECTION)

    // A row's reset: its part of the shadow back to the snapshot's, none
    // set in a theme's or a fresh install's: the surface's default again.
    private fun SettingItem.layered(surface: SurfaceId, part: ShadowPart): SettingItem = resettable(
        RowReset(
            differs = { now, then -> part.of(layer(now, surface)) != part.of(layer(then, surface)) },
            default = ThemeDefaults::onto,
            apply = { then -> edit(surface) { part.copied(it, layer(then, surface)) } }
        )
    )

    private fun edit(surface: SurfaceId, change: StyleConfig.(SurfaceShadow) -> SurfaceShadow) {
        val config = StyleConfig.decode(viewModel.state.value.prefs.styleConfig)
        val changed = config.withShadow(surface, config.change(config.shadowOf(surface) ?: SurfaceShadow.NONE))
        viewModel.set(Pref.styleConfig, changed.encode())
    }

    private fun withStrength(prefs: LauncherPrefs, surface: SurfaceId, strength: Int): LauncherPrefs {
        val config = StyleConfig.decode(prefs.styleConfig)
        val shadow = (config.shadowOf(surface) ?: SurfaceShadow.NONE).copy(strength = strength)
        return prefs.copy(styleConfig = config.withShadow(surface, shadow).encode())
    }

    private fun layer(prefs: LauncherPrefs, surface: SurfaceId): SurfaceShadow? =
        StyleConfig.decode(prefs.styleConfig).shadowOf(surface)

    private fun cast(prefs: LauncherPrefs, surface: SurfaceId): ShadowCast? = SurfaceShadows.of(prefs, surface)
}

// Nebula: the shadow switch's name, the home bar's as its old switch had it,
// so a search for that still finds it (OldNames).
@StringRes
internal fun shadowTitle(surface: SurfaceId): Int =
    if (surface == SurfaceId.SEARCH_BAR) R.string.search_bar_shadow_named else R.string.surface_shadow

@StringRes
internal fun directionLabel(direction: ShadowDirection): Int = when (direction) {
    ShadowDirection.DOWN -> R.string.shadow_direction_down
    ShadowDirection.DOWN_RIGHT -> R.string.shadow_direction_down_right
    ShadowDirection.RIGHT -> R.string.shadow_direction_right
    ShadowDirection.UP_RIGHT -> R.string.shadow_direction_up_right
    ShadowDirection.UP -> R.string.shadow_direction_up
    ShadowDirection.UP_LEFT -> R.string.shadow_direction_up_left
    ShadowDirection.LEFT -> R.string.shadow_direction_left
    ShadowDirection.DOWN_LEFT -> R.string.shadow_direction_down_left
    ShadowDirection.AROUND -> R.string.shadow_direction_around
}
