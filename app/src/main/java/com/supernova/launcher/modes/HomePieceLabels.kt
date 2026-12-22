package com.supernova.launcher.modes

import androidx.annotation.StringRes
import com.supernova.launcher.R

// What a piece and a mode are called, in menus and in Settings.
object HomePieceLabels {

    @StringRes
    fun of(piece: HomePiece): Int = when (piece) {
        HomePiece.LIST -> R.string.list_launcher
        HomePiece.LETTERS -> R.string.piece_letters
        HomePiece.SEARCH -> R.string.piece_search
        HomePiece.INDEX -> R.string.action_index_search
        HomePiece.BAR -> R.string.desktop_search_bar
    }

    @StringRes
    fun of(mode: LauncherMode): Int = when (mode) {
        LauncherMode.GRID -> R.string.mode_grid
        LauncherMode.LIST -> R.string.mode_list
        LauncherMode.INDEX -> R.string.mode_index
    }

    // What the style's home screen is, under its name where it is picked.
    @StringRes
    fun note(mode: LauncherMode): Int = when (mode) {
        LauncherMode.GRID -> R.string.mode_grid_note
        LauncherMode.LIST -> R.string.mode_list_note
        LauncherMode.INDEX -> R.string.mode_index_note
    }
}
