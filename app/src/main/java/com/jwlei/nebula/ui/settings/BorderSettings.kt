package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.settings.BorderLayer.layered
import com.jwlei.nebula.ui.theme.BorderPart
import com.jwlei.nebula.ui.theme.BorderSides
import com.jwlei.nebula.ui.theme.MaterialOverrides
import com.jwlei.nebula.ui.theme.OwnBorder
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceBorder
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceStyle
import com.jwlei.nebula.ui.theme.ThemeDefaults
import com.jwlei.nebula.ui.theme.ThemedColors
import com.jwlei.nebula.ui.theme.borderSwitched
import com.jwlei.nebula.ui.theme.inMode
import com.jwlei.nebula.ui.theme.pickedIn

// Nebula: the rows for a surface's outline (SurfaceBorder): a switch, with its
// type (BorderTypeRow), thickness, sides (where SurfaceBorder.SIDED) and
// colour folded under it while it is on. Kept in the surface's style, as its
// corner radius is, or with a group, in that kind's general style (Theme
// page). They show the border drawn; while the surface follows another style
// they set its own border (BorderLayer), over the colours it follows. Drawn
// as another surface (Same look as) it has that one's border, and they wait.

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

    // The border on or off; on starts Thin. Nebula: while the surface
    // follows another style, it says whose border it is (BorderLayer.note).
    fun toggle(
        context: Context,
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        group: SurfaceGroup? = null
    ): SettingItem.Toggle = SettingItem.Toggle(
        borderTitle(surface),
        subtitleText = { BorderLayer.note(context, it, surface, group) },
        get = { (styleOf(it, surface, group).borderWidth ?: 0) > 0 },
        set = { on ->
            edit(viewModel, surface, group, { borderSwitched(surface, on) }) {
                it.copy(borderWidth = SurfaceBorder.THIN_DP.takeIf { on })
            }
        }
    ).apply {
        // Its thickness goes with it: a reset, or its undo, isn't just Thin.
        fun width(prefs: LauncherPrefs) = styleOf(prefs, surface, group).borderWidth?.takeIf { it > 0 }
        resettable(
            RowReset({ a, b -> width(a) != width(b) }, ThemeDefaults::onto) { then ->
                edit(viewModel, surface, group, { it }) { it.copy(borderWidth = width(then)) }
            }
        )
    }.layered(viewModel, surface, group, BorderPart.WIDTH).unlessSameLook(surface, group)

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
                    { i ->
                        edit(viewModel, surface, group, { it.copy(width = WIDTHS[i]) }) {
                            it.copy(borderWidth = WIDTHS[i])
                        }
                    }
                )
            )
        }
    ).hiddenWhen { needsBorder(it, surface, group) }.unlessSameLook(surface, group)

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
                            edit(viewModel, surface, group, { it.copy(sides = sides[i].name) }) {
                                it.copy(borderSides = picked)
                            }
                        }
                    )
                )
            }
        ).resettable(
            BorderLayer.partReset(viewModel, surface, group, { BorderSides.of(it.borderSides) }) { style, then ->
                style.copy(borderSides = then.borderSides)
            }
        ).hiddenWhen { needsBorder(it, surface, group) }.layered(viewModel, surface, group, BorderPart.SIDES)
            .unlessSameLook(surface, group)
    }

    // The offered thickness for the one stored, the widest for any from
    // before that is wider.
    private fun widthIndex(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): Int =
        WIDTHS.indexOf((styleOf(prefs, surface, group).borderWidth ?: 0).coerceIn(WIDTHS.first(), WIDTHS.last()))

    internal fun needsBorder(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): SettingItem.HiddenBy? =
        needsOn(borderTitle(surface), (styleOf(prefs, surface, group).borderWidth ?: 0) == 0)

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
            // Following, Default is the surface's text, faint, as drawn without a colour.
            edit(viewModel, surface, group, { it.copy(color = hex) }) {
                it.pickedIn(night, it.inMode(night).copy(borderColor = hex.ifEmpty { null }))
            }
        }
        built.reset?.let { built.resettable(RowReset(it.differs, ThemeDefaults::onto, it.apply)) }
        return built
            .hiddenWhen { needsBorder(it, surface, group) ?: BorderTypeRow.needsLine(it, surface, group) }
            .layered(viewModel, surface, group, BorderPart.COLOR)
            .unlessSameLook(surface, group)
    }

    // The style the rows show: the one the surface is drawn with (its own,
    // or the one it follows with its own border over it), or the general one.
    internal fun styleOf(prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?): SurfaceStyle {
        val config = StyleConfig.decode(prefs.colors.styleConfig)
        return group?.let { MaterialOverrides.editedGeneral(config, it) } ?: MaterialOverrides.worn(config, surface)
    }

    // layered: the change to the surface's own border while it follows
    // (BorderLayer); change: to its style, or the kind's on the Theme page.
    internal fun edit(
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        group: SurfaceGroup?,
        layered: StyleConfig.(OwnBorder) -> OwnBorder,
        change: (SurfaceStyle) -> SurfaceStyle
    ) {
        if (BorderLayer.following(viewModel.state.value.prefs, surface, group)) {
            return BorderLayer.edit(viewModel, surface, layered)
        }
        viewModel.editStyle {
            if (group != null) {
                MaterialOverrides.withEditedGeneral(this, group, change(MaterialOverrides.editedGeneral(this, group)))
            } else {
                MaterialOverrides.withEdited(this, surface, change(MaterialOverrides.edited(this, surface)))
            }
        }
    }
}

// Nebula: the border switch's name, told apart where one page has two (the
// A-Z list's backgrounds, Search by index and its buttons), so the rows
// waiting on it lead to their own.
@androidx.annotation.StringRes
internal fun borderTitle(surface: SurfaceId): Int = when (surface) {
    SurfaceId.LIST_PANEL -> R.string.list_panel_border
    SurfaceId.LIST_APPS -> R.string.list_container_border
    SurfaceId.LETTERS -> R.string.list_letters_border
    SurfaceId.INDEX_TILE -> R.string.index_tile_border
    else -> R.string.surface_border
}
