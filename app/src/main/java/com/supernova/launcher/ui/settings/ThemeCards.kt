package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the Theme page's cards, one per kind of surface (SurfaceGroup).
// Each leads with the kind's general style (its colours, opacity and blur
// in the colour sheet), which starts the card without a label over it and
// opens onto the surfaces it covers (SettingsBlocks), each saying whether it follows that style or has its own, with a
// tap to its page. The kind's border stands beside it with an icon of its
// own, in view while the surfaces are folded: it is part of the general style, and
// a surface with its own style has its border on its page. Only the kind's row shows the colour
// icon: the surfaces under it take its colours unless they have their own.
// They open the page, under its preview; the home screen's tint and
// Settings belong to no kind, and close it on a card of their own (others).
class ThemeCards(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions,
    private val colorRow: BorderSettings.ColorRow
) {

    fun general(): List<SettingItem> =
        card(
            SurfaceGroup.PANELS,
            link(R.string.settings_section_dock, SurfaceId.DOCK),
            link(R.string.settings_section_drawer, SurfaceId.DRAWER)
        ) + card(
            SurfaceGroup.WINDOWS,
            link(R.string.settings_section_folders, SurfaceId.FOLDER),
            link(R.string.style_popup, SurfaceId.POPUP, page = R.string.settings_section_popup),
            link(
                R.string.style_cards, SurfaceId.CARDS,
                page = R.string.settings_section_feed, row = R.string.feed_card_colors
            ),
            link(
                R.string.index_tiles, SurfaceId.INDEX_TILE,
                page = R.string.action_index_search, row = R.string.index_tile_colors
            )
        ) + card(
            SurfaceGroup.BARS,
            link(R.string.desktop_search_bar, SurfaceId.SEARCH_BAR),
            link(R.string.drawer_search_bar, SurfaceId.DRAWER_SEARCH_BAR)
        )

    fun others(): List<SettingItem> =
        listOf(
            SettingItem.Header(R.string.style_group_surfaces),
            link(R.string.settings_section_home, SurfaceId.HOME),
            SettingItem.StyleTarget(
                R.string.settings, SurfaceId.SETTINGS, { actions.openStylePicker(SurfaceId.SETTINGS) }
            )
        )

    private fun card(group: SurfaceGroup, vararg members: SettingItem): List<SettingItem> {
        val sample = group.sample
        val kind = listOf(
            SettingItem.StyleTarget(
                EnumLabels.of(group), sample, { actions.openGeneralPicker(group) },
                group = group,
                subtitle = { context.getString(EnumLabels.membersOf(group)) }
            )
        )
        val border = listOfNotNull(
            BorderSettings.toggle(viewModel, sample, group).withIcon(R.drawable.ic_style_border),
            if (sample in SurfaceBorder.FADING) {
                BorderTypeRow.row(context, viewModel, sample, actions.pickChoice, group).nested()
            } else {
                null
            },
            BorderSettings.thickness(context, viewModel, sample, actions.pickChoice, group).nested(),
            // Only a kind whose sample can draw some sides has them: checked
            // before building the row, which refuses any other surface.
            if (sample in SurfaceBorder.SIDED) {
                BorderSettings.sides(context, viewModel, sample, actions.pickChoice, group).nested()
            } else {
                null
            },
            BorderSettings.generalColor(context, viewModel, group, colorRow).nested()
        )
        return kind + members.map { it.nested() } + border
    }

    // The surface's colours at a glance, whether they are its own, and a tap
    // that opens its page on its Colors row, or on Own style while it
    // follows the general one. The page is the one named title unless given.
    private fun link(
        @StringRes title: Int,
        surface: SurfaceId,
        @StringRes page: Int = title,
        @StringRes row: Int = R.string.surface_colors
    ): SettingItem = SettingItem.StyleTarget(
        title, surface,
        {
            val own = SurfaceRows.isOwn(viewModel.state.value.prefs, surface)
            actions.showSurface(page, if (own) row else R.string.surface_own_style)
        },
        subtitle = { prefs ->
            SurfaceGroup.of(surface)?.let { group ->
                if (SurfaceRows.isOwn(prefs, surface)) {
                    context.getString(R.string.theme_own_style)
                } else {
                    context.getString(R.string.general_follows, context.getString(EnumLabels.of(group)))
                }
            }
        }
    ).let { row -> if (SurfaceGroup.of(surface) != null) row.withoutStrip() else row }
}
