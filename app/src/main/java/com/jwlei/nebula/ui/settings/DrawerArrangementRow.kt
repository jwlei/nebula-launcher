package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPiece
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PartWrite
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.ui.DrawerStack
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.place
import com.jwlei.nebula.ui.placedAt

// Nebula: Arrangement, on the App drawer page: the drawer's bars and its apps in
// a list as they stand down the screen, dragged into place (DrawerStack) on a
// page with the whole drawer over it (ArrangementPage). The pages of the search bar
// and the tab bar lead to it. Under it in the page, Spacing has a distance for
// each, in the same order (DrawerRoomRows).
// tabBarMoves: whether some tabs have the tab bar elsewhere (DrawerTabRows).
internal class DrawerArrangementRow(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val tabBarMoves: (LauncherPrefs) -> Boolean
) {

    private val page = ArrangementPage(
        PreviewKind.DRAWER, ArrangementPage.Pieces(::label, ::icon, DrawerStack::shown, DrawerStack::moved), ::write
    ) { prefs ->
        listOfNotNull(
            R.string.arrangement_note.takeIf { DrawerExtras.of(prefs).dock.enabled },
            R.string.arrangement_tabs_move.takeIf { tabBarMoves(prefs) }
        )
    }

    val row: SettingItem = SettingItem.Row(
        R.string.arrangement,
        subtitle = { prefs -> DrawerStack.shown(prefs).joinToString { context.getString(label(it)) } },
        onClick = { page.open(context, viewModel) }
    ).resettable(RowReset.of(DrawerStack::of) { write(DrawerStack.with(viewModel.state.value.prefs, it)) })
        .hiddenWhen {
            needsOn(R.string.search_bar_show, DrawerStack.shown(it).size < 2, R.string.drawer_search_bar)
        }.searchableBy(R.string.search_bar_place).searchableBy(R.string.drawer_tab_bar)

    // The order's own parts of those texts alone, on what the store holds.
    private fun write(next: LauncherPrefs) {
        val order = DrawerExtras.of(next).bars
        val place = SearchBarConfig.decode(next.search.searchBarConfig).drawer.place
        viewModel.setAll(
            listOf(
                PartWrite.extras(next) { copy(bars = order) },
                PrefWrite(Pref.drawerTabBar, next.drawer.drawerTabBar),
                PartWrite.searchBars(next) {
                    if (drawer.place == place) this else copy(drawer = drawer.placedAt(place))
                }
            )
        )
    }

    internal companion object {
        // A row about a bar that the order puts elsewhere.
        fun hides(elsewhere: Boolean): SettingItem.HiddenBy? = SettingItem.HiddenBy(
            R.string.arrangement, SettingItem.HiddenBy.Needs.OTHER, R.string.settings_section_drawer
        ).takeIf { elsewhere }

        @StringRes
        private fun label(piece: DrawerPiece): Int = when (piece) {
            DrawerPiece.SEARCH -> R.string.drawer_search_bar
            DrawerPiece.TABS -> R.string.group_tab_bar
            DrawerPiece.APPS -> R.string.picker_tab_apps
            DrawerPiece.DOCK -> R.string.drawer_dock
        }

        private fun icon(piece: DrawerPiece): Int = when (piece) {
            DrawerPiece.SEARCH -> R.drawable.ic_settings_search
            DrawerPiece.TABS -> R.drawable.ic_settings_tab_bar
            DrawerPiece.APPS -> R.drawable.ic_settings_drawer
            DrawerPiece.DOCK -> R.drawable.ic_settings_dock
        }
    }
}
