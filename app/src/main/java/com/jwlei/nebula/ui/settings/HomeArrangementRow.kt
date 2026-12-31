package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.ui.HomeStack
import com.jwlei.nebula.ui.HomeStack.Piece
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.editSearchBars
import com.jwlei.nebula.ui.place
import com.jwlei.nebula.ui.placedAt

// Nebula: Arrangement on the Home screen page, as the App drawer page's
// (DrawerArrangementRow): the search bar, the grid and the dock (HomeStack). It
// waits on a search bar with a fixed place, the one thing that moves.
internal class HomeArrangementRow(private val context: Context, private val viewModel: LauncherViewModel) {

    private val page = ArrangementPage(
        PreviewKind.HOME, ArrangementPage.Pieces(::label, ::icon, HomeStack::shown, HomeStack::moved), ::write
    ) { listOfNotNull(R.string.home_order_note.takeIf { _ -> it.dock.dockEnabled }) }

    val row: SettingItem = SettingItem.Row(
        R.string.arrangement,
        subtitle = { prefs -> HomeStack.shown(prefs).joinToString { context.getString(label(it)) } },
        onClick = { page.open(context, viewModel) }
    ).resettable(RowReset.of(HomeStack::of) { write(HomeStack.with(viewModel.state.value.prefs, it)) })
        .blockedWhen { prefs -> R.string.needs_bar_to_order.takeIf { Piece.SEARCH !in HomeStack.shown(prefs) } }
        .shownFor(LauncherMode.GRID)
        .searchableBy(R.string.search_bar_place)

    // The bar's place alone, on what the store holds.
    private fun write(next: LauncherPrefs) {
        val place = SearchBarConfig.decode(next.search.searchBarConfig).desktop.place
        viewModel.editSearchBars { if (desktop.place == place) this else copy(desktop = desktop.placedAt(place)) }
    }

    @StringRes
    private fun label(piece: Piece): Int = when (piece) {
        Piece.SEARCH -> R.string.desktop_search_bar
        Piece.GRID -> R.string.preview_grid
        Piece.DOCK -> R.string.settings_section_dock
    }

    @DrawableRes
    private fun icon(piece: Piece): Int = when (piece) {
        Piece.SEARCH -> R.drawable.ic_settings_search
        Piece.GRID -> R.drawable.ic_settings_drawer
        Piece.DOCK -> R.drawable.ic_settings_dock
    }
}
