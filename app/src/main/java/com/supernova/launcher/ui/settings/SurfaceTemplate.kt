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
import com.supernova.launcher.ui.theme.SurfaceShadows
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: the rows every surface's page has, in the Dock page's order: whose
// style it wears (Custom style, Same look as), then Appearance: its colours,
// opacity and blur (the Style sheet), its corners, its border and, where it
// can cast one, its shadow (ShadowRows); then its room, out from it and in
// from it, top, bottom and sides apart. A surface page adds what is its own
// around them, and leaves out a part it can't draw (Own.parts), so no row
// does nothing.
internal class SurfaceTemplate(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions
) {

    // Nebula: the shadow's group, for a page that places it itself (one
    // whose shadow waits on a background of its own).
    val shadow = ShadowRows(context, viewModel, actions.pickChoice)

    // The template's rows a surface may go without: a corner kept in its
    // style, each side of its room, and its shadow (only those in
    // SurfaceShadows.SURFACES have one to go without).
    enum class Part(@StringRes val title: Int, @StringRes val short: Int, val margin: Boolean) {
        CORNER(R.string.style_corner_radius, R.string.style_corner_radius, false),
        MARGIN_TOP(R.string.surface_margin_top, R.string.tab_bar_top, true),
        MARGIN_BOTTOM(R.string.surface_margin_bottom, R.string.tab_bar_bottom, true),
        MARGIN_SIDE(R.string.surface_margin_side, R.string.spacing_side, true),
        PADDING_TOP(R.string.surface_padding_top, R.string.tab_bar_top, false),
        PADDING_BOTTOM(R.string.surface_padding_bottom, R.string.tab_bar_bottom, false),
        PADDING_SIDE(R.string.surface_padding_side, R.string.spacing_side, false),
        SHADOW(R.string.surface_shadow, R.string.surface_shadow, false);

        // The side's amount in a surface's spacing, null while unset.
        fun read(spacing: Spacing): Int? = when (this) {
            MARGIN_TOP -> spacing.marginTop
            MARGIN_BOTTOM -> spacing.marginBottom
            MARGIN_SIDE -> spacing.marginSide
            PADDING_TOP -> spacing.paddingTop
            PADDING_BOTTOM -> spacing.paddingBottom
            PADDING_SIDE -> spacing.paddingSide
            CORNER, SHADOW -> null
        }

        fun write(spacing: Spacing, dp: Int): Spacing = when (this) {
            MARGIN_TOP -> spacing.copy(marginTop = dp)
            MARGIN_BOTTOM -> spacing.copy(marginBottom = dp)
            MARGIN_SIDE -> spacing.copy(marginSide = dp)
            PADDING_TOP -> spacing.copy(paddingTop = dp)
            PADDING_BOTTOM -> spacing.copy(paddingBottom = dp)
            PADDING_SIDE -> spacing.copy(paddingSide = dp)
            CORNER, SHADOW -> spacing
        }

        companion object {
            val ALL = entries.toSet()
            val MARGINS = listOf(MARGIN_TOP, MARGIN_BOTTOM, MARGIN_SIDE)
            val PADDINGS = listOf(PADDING_TOP, PADDING_BOTTOM, PADDING_SIDE)

            // The rows' titles, for a page that greys some of them.
            fun titles(parts: List<Part>): Set<Int> = parts.map { it.title }.toSet()
        }
    }

    // What a surface has in place of the template's own: its corner row
    // (one kept elsewhere than its style), the room it has while none is
    // set (so an old pref keeps its value), the least its padding goes to
    // (0 where it can't pull in), which parts it has, a side's own bounds
    // where they differ, and rows of its room that are its own (a gap),
    // in the fold after the template's.
    class Own(
        val corner: SettingItem? = null,
        val room: (LauncherPrefs) -> Spacing = { Spacing() },
        val paddingMin: Int = SurfaceSpacing.PADDING_MIN,
        val parts: Set<Part> = Part.ALL,
        val limits: Map<Part, IntRange> = emptyMap(),
        val roomRows: List<SettingItem> = emptyList()
    ) {
        fun range(part: Part): IntRange =
            limits[part] ?: if (part.margin) 0..SurfaceSpacing.MARGIN_MAX else paddingMin..SurfaceSpacing.PADDING_MAX
    }

    fun rows(surface: SurfaceId, borderColor: BorderSettings.ColorRow, own: Own = Own()): List<SettingItem> =
        whose(surface) + SettingItem.Header(R.string.group_appearance) + look(surface, borderColor, own) +
            spacing(surface, own)

    // title: the Same look as row's, where a page names it apart.
    fun whose(surface: SurfaceId, @StringRes title: Int = SameAsTitles.of(surface)): List<SettingItem> = listOf(
        SurfaceRows.own(context, viewModel, surface),
        SurfaceRows.sameAs(context, viewModel, surface, title)
    )

    fun appearance(
        surface: SurfaceId,
        borderColor: BorderSettings.ColorRow,
        corner: SettingItem? = null
    ): List<SettingItem> =
        listOf(SettingItem.Header(R.string.group_appearance)) + look(surface, borderColor, Own(corner = corner))

    // The Appearance group's rows without its header, for a page that has
    // its own (several surfaces on one page): the colours (colors, where
    // the page names its row), the corner, the border and the shadow.
    fun look(
        surface: SurfaceId,
        borderColor: BorderSettings.ColorRow,
        own: Own = Own(),
        colors: SettingItem = SurfaceRows.colors(context, actions, surface)
    ): List<SettingItem> =
        listOfNotNull(colors, own.corner ?: corners(surface).takeIf { Part.CORNER in own.parts }) +
            border(surface, borderColor) +
            if (Part.SHADOW in own.parts && surface in SurfaceShadows.SURFACES) {
                shadow.rows(surface, borderColor)
            } else {
                emptyList()
            }

    // Nebula: the border rows set the surface's own border whether it has
    // its own style or follows another (BorderLayer); its type and sides
    // only where it can fade or run along some sides. Not nested under the
    // colours: they stay open while the surface follows another style.
    fun border(surface: SurfaceId, borderColor: BorderSettings.ColorRow): List<SettingItem> = listOfNotNull(
        BorderSettings.toggle(context, viewModel, surface),
        // Checked before building: the rows refuse any other surface.
        if (surface in SurfaceBorder.FADING) {
            BorderTypeRow.row(context, viewModel, surface, actions.pickChoice).nested()
        } else {
            null
        },
        BorderSettings.thickness(context, viewModel, surface, actions.pickChoice).nested(),
        if (surface in SurfaceBorder.SIDED) {
            BorderSettings.sides(context, viewModel, surface, actions.pickChoice).nested()
        } else {
            null
        },
        BorderSettings.color(context, viewModel, surface, row = borderColor).nested()
    )

    // One radius for all four corners, kept in the surface's own style.
    private fun corners(surface: SurfaceId): SettingItem = SettingItem.Slider(
        R.string.style_corner_radius, min = 0, max = CORNER_MAX,
        get = { corner(it, surface) ?: CORNER_DEFAULT },
        set = { v -> viewModel.set(Pref.styleConfig, withCorner(viewModel.state.value.prefs, surface, v).styleConfig) },
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = { prefs, v -> withCorner(prefs, surface, v) }
    ).ownOnly(surface).unlessSameLook(surface)

    // The Layout group with the room's fold, none with no room to set.
    fun spacing(surface: SurfaceId, own: Own = Own()): List<SettingItem> =
        room(surface, own).let { if (it.isEmpty()) it else listOf(SettingItem.Header(R.string.group_layout)) + it }

    // Padding and margins, folded, for a page with a Layout group of its
    // own: the margin out from the surface's top, bottom and sides, then
    // its padding in from them, each one the surface has.
    fun room(surface: SurfaceId, own: Own = Own()): List<SettingItem> {
        val margins = Part.MARGINS.filter { it in own.parts }
        val paddings = Part.PADDINGS.filter { it in own.parts }
        if (margins.isEmpty() && paddings.isEmpty() && own.roomRows.isEmpty()) return emptyList()
        val room = Room(surface, own)
        return listOf(SettingsFold.head(R.string.padding_margins) { summary(it, room, margins, paddings) }) +
            block(R.string.widget_margin, margins, room) + block(R.string.padding, paddings, room) +
            own.roomRows.map { it.nested(maxOf(it.nestLevel, 1)) }
    }

    private fun block(@StringRes label: Int, parts: List<Part>, room: Room): List<SettingItem> =
        if (parts.isEmpty()) emptyList() else listOf(SettingsFold.label(label)) + parts.map(room::row)

    // Each side's row reads the surface's set amount, else the one it has
    // unset, and writes its own.
    private inner class Room(private val surface: SurfaceId, private val own: Own) {
        fun dp(prefs: LauncherPrefs, part: Part): Int =
            (part.read(SurfaceSpacing.of(prefs, surface)) ?: part.read(own.room(prefs)) ?: 0)
                .coerceIn(own.range(part))

        fun row(part: Part): SettingItem = SettingItem.Slider(
            part.title, min = own.range(part).first, max = own.range(part).last,
            get = { dp(it, part) },
            set = { v ->
                val next = SurfaceSpacing.with(viewModel.state.value.prefs, surface) { part.write(it, v) }
                viewModel.set(Pref.styleConfig, next.styleConfig)
            },
            display = { context.getString(R.string.padding_dp_value, it) },
            preview = { prefs, v -> SurfaceSpacing.with(prefs, surface) { part.write(it, v) } }
        ).nested()
    }

    // "Margin 8 × 4 · Padding 8 × 4", side by top; a surface with other
    // sides names each ("Side 24 · Bottom 16").
    private fun summary(prefs: LauncherPrefs, room: Room, margins: List<Part>, paddings: List<Part>): String =
        listOf(R.string.widget_margin to margins, R.string.padding to paddings)
            .filter { (_, parts) -> parts.isNotEmpty() }
            .joinToString(context.getString(R.string.separator)) { (name, parts) ->
                if (parts.size == Part.MARGINS.size) {
                    SettingsFold.pair(context, name, room.dp(prefs, parts.last()), room.dp(prefs, parts.first()))
                } else {
                    parts.joinToString(context.getString(R.string.separator)) {
                        context.getString(R.string.fold_named_value, context.getString(it.short), room.dp(prefs, it))
                    }
                }
            }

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
