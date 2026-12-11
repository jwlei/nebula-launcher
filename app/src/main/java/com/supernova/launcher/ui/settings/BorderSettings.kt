package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.BorderSides
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceStyle

// Nebula: the rows for a surface's outline (SurfaceBorder) on its page: its
// width (Off, Thin, Thick), its sides (where SurfaceBorder.SIDED), then its
// colour while it has one. All are kept in the surface's style, as its corner radius is,
// or with a group, in that kind's general style (Theme page).

object BorderSettings {

    // The catalogue's colour row (Rows.color), which this can't build itself.
    fun interface ColorRow {
        fun build(title: Int, current: (LauncherPrefs) -> String, default: Int, onPick: (String) -> Unit): SettingItem
    }

    // The widths offered, in dp: Off, Thin, Thick.
    private val WIDTHS = listOf(0, SurfaceBorder.THIN_DP, SurfaceBorder.MAX_DP)
    private val WIDTH_LABELS = listOf(R.string.mode_off, R.string.border_thin, R.string.border_thick)

    private val SIDE_LABELS = mapOf(
        BorderSides.ALL to R.string.border_sides_all,
        BorderSides.TOP to R.string.border_sides_top,
        BorderSides.BOTTOM to R.string.border_sides_bottom,
        BorderSides.TOP_BOTTOM to R.string.border_sides_top_bottom,
        BorderSides.LEFT_RIGHT to R.string.border_sides_left_right
    )

    fun width(
        context: Context,
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        pick: (Choice) -> Unit,
        group: SurfaceGroup? = null
    ) = SettingItem.Row(
        R.string.surface_border,
        subtitle = { context.getString(WIDTH_LABELS[widthIndex(it, surface, group)]) },
        onClick = {
            pick(
                Choice(
                    R.string.surface_border, WIDTH_LABELS.map(context::getString),
                    widthIndex(viewModel.state.value.prefs, surface, group),
                    { i -> edit(viewModel, surface, group) { it.copy(borderWidth = WIDTHS[i].takeIf { w -> w > 0 }) } }
                )
            )
        }
    )

    // Which sides the border runs along.
    fun sides(
        context: Context,
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        pick: (Choice) -> Unit,
        group: SurfaceGroup? = null
    ): SettingItem {
        require(surface in SurfaceBorder.SIDED) { "No sides for $surface" }
        val sides = BorderSides.entries
        return SettingItem.Row(
            R.string.border_sides,
            subtitle = {
                context.getString(SIDE_LABELS.getValue(BorderSides.of(styleOf(it, surface, group).borderSides)))
            },
            onClick = {
                val now = BorderSides.of(styleOf(viewModel.state.value.prefs, surface, group).borderSides)
                pick(
                    Choice(
                        R.string.border_sides, sides.map { context.getString(SIDE_LABELS.getValue(it)) },
                        sides.indexOf(now),
                        { i ->
                            val picked = sides[i].takeIf { it != BorderSides.ALL }?.name
                            edit(viewModel, surface, group) { it.copy(borderSides = picked) }
                        }
                    )
                )
            }
        ).hiddenWhen { needsBorder(it, surface, group) }
    }

    // The nearest offered width to the one stored (a wider one from before
    // is Thick).
    private fun widthIndex(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): Int {
        val stored = (styleOf(prefs, surface, group).borderWidth ?: 0).coerceIn(0, SurfaceBorder.MAX_DP)
        return WIDTHS.indexOf(stored).coerceAtLeast(0)
    }

    private fun needsBorder(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): SettingItem.HiddenBy? =
        SettingItem.HiddenBy(R.string.surface_border, SettingItem.HiddenBy.Needs.ON)
            .takeIf { (styleOf(prefs, surface, group).borderWidth ?: 0) == 0 }

    // Default: the surface's text, faint, as drawn without a colour.
    // hidden: why the surface's background isn't there to outline.
    fun color(
        context: Context,
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        hidden: (LauncherPrefs) -> SettingItem.HiddenBy? = { null },
        row: ColorRow
    ): SettingItem = colorRow(context, viewModel, surface to null, row).hiddenWhen(hidden)

    // A kind's general border colour, on the Theme page.
    fun generalColor(context: Context, viewModel: LauncherViewModel, group: SurfaceGroup, row: ColorRow): SettingItem =
        colorRow(context, viewModel, group.sample to group, row)

    private fun colorRow(
        context: Context,
        viewModel: LauncherViewModel,
        target: Pair<SurfaceId, SurfaceGroup?>,
        row: ColorRow
    ): SettingItem {
        val (surface, group) = target
        return row.build(
            R.string.surface_border_color,
            { styleOf(it, surface, group).borderColor.orEmpty() },
            SurfaceBorder.color(SurfaceStyle(), Styles.resolve(context, viewModel.state.value.prefs).of(surface).text)
        ) { hex -> edit(viewModel, surface, group) { it.copy(borderColor = hex.ifEmpty { null }) } }
            .hiddenWhen { prefs -> needsBorder(prefs, surface, group) }
    }

    // The style the rows set: the surface's own, or the general one.
    private fun styleOf(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): SurfaceStyle {
        val config = StyleConfig.decode(prefs.styleConfig)
        return group?.let(config::generalFor) ?: config.styleFor(surface)
    }

    private fun edit(
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        group: SurfaceGroup?,
        change: (SurfaceStyle) -> SurfaceStyle
    ) {
        val config = StyleConfig.decode(viewModel.state.value.prefs.styleConfig)
        val changed = group?.let { config.withGeneral(it, change(config.generalFor(it))) }
            ?: config.with(surface, change(config.styleFor(surface)))
        viewModel.set(Pref.styleConfig, changed.encode())
    }
}
