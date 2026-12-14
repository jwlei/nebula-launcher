package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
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
// They follow the launcher's colours; the home screen's tint and the link
// to Settings' own look (SettingsLookPage) belong to no kind, and close the
// page on a card of their own, without a label as the kinds' (others).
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
            link(R.string.settings_section_drawer, SurfaceId.DRAWER),
            listLink(R.string.list_panel, SurfaceId.LIST_PANEL, R.string.list_panel_colors)
        ) + card(
            SurfaceGroup.WINDOWS,
            link(R.string.settings_section_folders, SurfaceId.FOLDER),
            link(R.string.style_popup, SurfaceId.POPUP, page = R.string.group_popup),
            link(
                R.string.style_cards, SurfaceId.CARDS,
                page = R.string.settings_section_feed, row = R.string.feed_card_colors
            ),
            link(
                R.string.index_tiles, SurfaceId.INDEX_TILE,
                page = R.string.action_index_search, row = R.string.index_tile_colors
            ),
            listLink(R.string.list_container, SurfaceId.LIST_APPS, R.string.list_container_colors)
        ) + card(
            SurfaceGroup.BARS,
            link(R.string.desktop_search_bar, SurfaceId.SEARCH_BAR),
            link(R.string.drawer_search_bar, SurfaceId.DRAWER_SEARCH_BAR),
            listLink(R.string.list_letters, SurfaceId.LETTERS, R.string.list_letters_colors)
        )

    fun others(): List<SettingItem> =
        listOf(
            link(R.string.settings_section_home, SurfaceId.HOME).leadingCard(),
            SettingsLookPage.link(context, actions)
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

    // One of the A-Z list's, listed while that is the home screen.
    private fun listLink(@StringRes title: Int, surface: SurfaceId, @StringRes row: Int): SettingItem =
        link(title, surface, page = R.string.home_list, row = row).hiddenWhen { prefs ->
            SettingItem.HiddenBy(R.string.launcher_mode, SettingItem.HiddenBy.Needs.OTHER, R.string.launcher_style)
                .takeIf { HomeScreens.mode(prefs) != LauncherMode.LIST }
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
            actions.showSurface(page, if (own) row else SurfaceRows.ownTitle(surface))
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
