package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPiece
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.ui.DrawerStack
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: Bar order, on the App drawer page: the drawer's bars and its apps in
// a list as they stand down the screen, dragged into place (DrawerStack). The
// pages of the search bar and the tab bar lead to it. Under it in the page,
// Spacing has a distance for each, in the same order (DrawerRoomRows).
internal class DrawerBarOrderRow(private val context: Context, private val viewModel: LauncherViewModel) {

    val row: SettingItem = SettingItem.Row(
        R.string.drawer_bar_order,
        subtitle = { prefs -> DrawerStack.shown(prefs).joinToString { context.getString(label(it)) } },
        onClick = ::open
    ).resettable(RowReset.of(DrawerStack::of) { write(DrawerStack.with(viewModel.state.value.prefs, it)) })
        .hiddenWhen {
            needsOn(R.string.search_bar_show, DrawerStack.shown(it).size < 2, R.string.drawer_search_bar)
        }.searchableBy(R.string.search_bar_place).searchableBy(R.string.drawer_tab_bar)

    private fun open() {
        // Kept here: what a move stores comes back only once it is written.
        var prefs = viewModel.state.value.prefs
        val note = if (DrawerExtras.of(prefs).dock.enabled) R.string.drawer_bar_order_note else 0
        OrderRows.show(context, viewModel, R.string.drawer_bar_order, note) {
            OrderRows(it, ::label, ::icon) { piece, to ->
                prefs = DrawerStack.moved(prefs, piece, to)
                write(prefs)
                DrawerStack.shown(prefs)
            }.draw(DrawerStack.shown(prefs))
        }
    }

    private fun write(next: LauncherPrefs) = viewModel.setAll(
        listOf(
            PrefWrite(Pref.drawerExtras, next.drawer.drawerExtras),
            PrefWrite(Pref.drawerTabBar, next.drawer.drawerTabBar),
            PrefWrite(Pref.searchBarConfig, next.search.searchBarConfig)
        )
    )

    internal companion object {
        // A row about a bar that the order puts elsewhere.
        fun hides(elsewhere: Boolean): SettingItem.HiddenBy? = SettingItem.HiddenBy(
            R.string.drawer_bar_order, SettingItem.HiddenBy.Needs.OTHER, R.string.settings_section_drawer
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
