package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.BorderSides
import com.supernova.launcher.ui.theme.MaterialOverrides
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceStyle
import com.supernova.launcher.ui.theme.ThemeDefaults
import com.supernova.launcher.ui.theme.ThemedColors
import com.supernova.launcher.ui.theme.editedIn
import com.supernova.launcher.ui.theme.inMode

// Nebula: the rows for a surface's outline (SurfaceBorder) on its page: a
// switch, with its type (BorderTypeRow), its thickness (Thin, Thick, Extra thick), its sides (where
// SurfaceBorder.SIDED) and its colour folded under it while it is on. All
// are kept in the surface's style, as its corner radius is,
// or with a group, in that kind's general style (Theme page).

object BorderSettings {

    // The catalogue's colour row (Rows.color), which this can't build itself.
    fun interface ColorRow {
        fun build(title: Int, current: (LauncherPrefs) -> String, default: Int, onPick: (String) -> Unit): SettingItem
    }

    // The thicknesses offered, in dp.
    internal val WIDTHS = (SurfaceBorder.THIN_DP..SurfaceBorder.MAX_DP).toList()
    internal val WIDTH_LABELS = listOf(R.string.border_thin, R.string.border_thick, R.string.border_extra_thick)

    private val SIDE_LABELS = mapOf(
        BorderSides.ALL to R.string.border_sides_all,
        BorderSides.TOP to R.string.border_sides_top,
        BorderSides.BOTTOM to R.string.border_sides_bottom,
        BorderSides.TOP_BOTTOM to R.string.border_sides_top_bottom,
        BorderSides.LEFT_RIGHT to R.string.border_sides_left_right
    )

    // The border on or off; on starts Thin.
    fun toggle(
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        group: SurfaceGroup? = null
    ) = SettingItem.Toggle(
        R.string.surface_border,
        get = { (styleOf(it, surface, group).borderWidth ?: 0) > 0 },
        set = { on -> edit(viewModel, surface, group) { it.copy(borderWidth = SurfaceBorder.THIN_DP.takeIf { on }) } }
    ).apply {
        // Its thickness goes with it: a reset, or its undo, isn't just Thin.
        fun width(prefs: LauncherPrefs) = styleOf(prefs, surface, group).borderWidth?.takeIf { it > 0 }
        resettable(
            RowReset({ a, b -> width(a) != width(b) }, ThemeDefaults::onto) { then ->
                edit(viewModel, surface, group) { it.copy(borderWidth = width(then)) }
            }
        )
    }

    // How thick the border is, while there is one.
    fun thickness(
        context: Context,
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        pick: (Choice) -> Unit,
        group: SurfaceGroup? = null
    ): SettingItem = SettingItem.Row(
        R.string.border_thickness,
        subtitle = { context.getString(WIDTH_LABELS[widthIndex(it, surface, group)]) },
        onClick = {
            pick(
                Choice(
                    R.string.border_thickness, WIDTH_LABELS.map(context::getString),
                    widthIndex(viewModel.state.value.prefs, surface, group),
                    { i -> edit(viewModel, surface, group) { it.copy(borderWidth = WIDTHS[i]) } }
                )
            )
        }
    ).hiddenWhen { needsBorder(it, surface, group) }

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

    // The offered thickness for the one stored, the widest for any from
    // before that is wider.
    private fun widthIndex(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): Int =
        WIDTHS.indexOf((styleOf(prefs, surface, group).borderWidth ?: 0).coerceIn(WIDTHS.first(), WIDTHS.last()))

    internal fun needsBorder(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): SettingItem.HiddenBy? =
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
        val night = ThemedColors.isNight(context)
        val built = row.build(
            R.string.surface_border_color,
            { styleOf(it, surface, group).inMode(night).borderColor.orEmpty() },
            SurfaceBorder.color(SurfaceStyle(), Styles.resolve(context, viewModel.state.value.prefs).of(surface).text)
        ) { hex ->
            edit(viewModel, surface, group) {
                it.editedIn(night, it.inMode(night).copy(borderColor = hex.ifEmpty { null }))
            }
        }
        built.reset?.let { built.resettable(RowReset(it.differs, ThemeDefaults::onto, it.apply)) }
        return built
            .hiddenWhen { needsBorder(it, surface, group) ?: BorderTypeRow.needsLine(it, surface, group) }
            // A surface's own wins over Material You (MaterialOverrides).
            .blockedWhen { prefs ->
                R.string.material_sets_color.takeIf { group != null && MaterialSurfaces.on(prefs) }
            }
    }

    // The style the rows show: the one the surface is drawn with (its own,
    // or the one it follows, while they only read), or the general one.
    internal fun styleOf(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): SurfaceStyle {
        val config = StyleConfig.decode(prefs.styleConfig)
        return group?.let(config::generalFor) ?: MaterialOverrides.worn(config, surface)
    }

    internal fun edit(
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        group: SurfaceGroup?,
        change: (SurfaceStyle) -> SurfaceStyle
    ) {
        val config = StyleConfig.decode(viewModel.state.value.prefs.styleConfig)
        val changed = group?.let { config.withGeneral(it, change(config.generalFor(it))) }
            ?: MaterialOverrides.withEdited(config, surface, change(MaterialOverrides.edited(config, surface)))
        viewModel.set(Pref.styleConfig, changed.encode())
    }
}
