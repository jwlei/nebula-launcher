package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.Spacing
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: the rows every surface's page has, in the Dock page's order: whose
// style it wears (Own style, Same look as), then Appearance: its colours,
// opacity and blur (the Style sheet), its corners and its border; then its
// room, out from it and in from it, top, bottom and sides apart. A surface
// page adds what is its own around them.
internal class SurfaceTemplate(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions
) {

    fun rows(surface: SurfaceId, borderColor: BorderSettings.ColorRow): List<SettingItem> =
        whose(surface) + appearance(surface, borderColor) + spacing(surface)

    fun whose(surface: SurfaceId): List<SettingItem> = listOf(
        SurfaceRows.own(context, viewModel, surface, actions),
        SurfaceRows.sameAs(context, viewModel, surface)
    )

    // Nebula: the border rows set the surface's own border whether it has
    // its own style or follows another (BorderLayer); its type and sides
    // only where it can fade or run along some sides.
    fun appearance(surface: SurfaceId, borderColor: BorderSettings.ColorRow): List<SettingItem> = listOfNotNull(
        SettingItem.Header(R.string.group_appearance),
        SurfaceRows.colors(context, actions, surface),
        corners(surface).ownOnly(surface).nested(),
        BorderSettings.toggle(context, viewModel, surface).nested(),
        // Checked before building: the rows refuse any other surface.
        if (surface in SurfaceBorder.FADING) {
            BorderTypeRow.row(context, viewModel, surface, actions.pickChoice).nested(2)
        } else {
            null
        },
        BorderSettings.thickness(context, viewModel, surface, actions.pickChoice).nested(2),
        if (surface in SurfaceBorder.SIDED) {
            BorderSettings.sides(context, viewModel, surface, actions.pickChoice).nested(2)
        } else {
            null
        },
        BorderSettings.color(context, viewModel, surface, row = borderColor).nested(2)
    )

    // One radius for all four corners, kept in the surface's own style.
    private fun corners(surface: SurfaceId): SettingItem = SettingItem.Slider(
        R.string.style_corner_radius, min = 0, max = CORNER_MAX,
        get = { corner(it, surface) ?: CORNER_DEFAULT },
        set = { v -> viewModel.set(Pref.styleConfig, withCorner(viewModel.state.value.prefs, surface, v).styleConfig) },
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = { prefs, v -> withCorner(prefs, surface, v) }
    )

    // Padding & margins, folded: the margin out from the surface's top,
    // bottom and sides, then its padding in from them.
    fun spacing(surface: SurfaceId): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_layout),
        SettingsFold.head(R.string.padding_margins) { summary(SurfaceSpacing.of(it, surface)) },
        SettingsFold.label(R.string.widget_margin),
        room(surface, R.string.surface_margin_top, 0, { it.marginTop }) { s, v -> s.copy(marginTop = v) },
        room(surface, R.string.surface_margin_bottom, 0, { it.marginBottom }) { s, v -> s.copy(marginBottom = v) },
        room(surface, R.string.surface_margin_side, 0, { it.marginSide }) { s, v -> s.copy(marginSide = v) },
        SettingsFold.label(R.string.padding),
        room(surface, R.string.surface_padding_top, SurfaceSpacing.PADDING_MIN, { it.paddingTop }) { s, v ->
            s.copy(paddingTop = v)
        },
        room(surface, R.string.surface_padding_bottom, SurfaceSpacing.PADDING_MIN, { it.paddingBottom }) { s, v ->
            s.copy(paddingBottom = v)
        },
        room(surface, R.string.surface_padding_side, SurfaceSpacing.PADDING_MIN, { it.paddingSide }) { s, v ->
            s.copy(paddingSide = v)
        }
    )

    private fun room(
        surface: SurfaceId,
        @StringRes title: Int,
        min: Int,
        get: (Spacing) -> Int?,
        put: (Spacing, Int) -> Spacing
    ): SettingItem = SettingItem.Slider(
        title, min = min, max = if (min < 0) SurfaceSpacing.PADDING_MAX else SurfaceSpacing.MARGIN_MAX,
        get = { get(SurfaceSpacing.of(it, surface)) ?: 0 },
        set = { v ->
            val next = SurfaceSpacing.with(viewModel.state.value.prefs, surface) { put(it, v) }
            viewModel.set(Pref.styleConfig, next.styleConfig)
        },
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = { prefs, v -> SurfaceSpacing.with(prefs, surface) { put(it, v) } }
    ).nested()

    private fun summary(spacing: Spacing): String =
        SettingsFold.pair(context, R.string.widget_margin, spacing.marginSide ?: 0, spacing.marginTop ?: 0) + " · " +
            SettingsFold.pair(context, R.string.padding, spacing.paddingSide ?: 0, spacing.paddingTop ?: 0)

    companion object {
        const val CORNER_MAX = 64
        const val CORNER_DEFAULT = 24

        // The surface's own corner, null while it has none set.
        fun corner(prefs: LauncherPrefs, surface: SurfaceId): Int? =
            StyleConfig.decode(prefs.styleConfig).styleFor(surface).cornerRadii?.firstOrNull()?.toInt()

        fun withCorner(prefs: LauncherPrefs, surface: SurfaceId, dp: Int): LauncherPrefs {
            val config = StyleConfig.decode(prefs.styleConfig)
            val style = config.styleFor(surface).copy(cornerRadii = List(CORNERS) { dp.toFloat() })
            return prefs.copy(styleConfig = config.with(surface, style).encode())
        }

        private const val CORNERS = 4
    }
}
