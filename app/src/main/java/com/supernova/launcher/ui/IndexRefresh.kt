package com.supernova.launcher.ui

// Nebula: what Search by index (IndexSearchPanel) has to redraw when the
// drawer's apps or look change under it. Pure, for tests.
internal enum class IndexRefresh {
    // Only the open letter's rows, in place: nothing moves or fades.
    ROWS,

    // The open letter from its header down.
    LETTER,

    // The letters, also from a letter left with no apps.
    TILES,

    NONE;

    companion object {
        // openKey: the letter open, null on the tiles. restyled: the colours,
        // font, tile settings or width differ from those drawn.
        fun of(openKey: String?, shownKeys: List<String>, keys: List<String>, restyled: Boolean): IndexRefresh = when {
            openKey != null && openKey !in keys -> TILES
            openKey != null -> if (restyled) LETTER else ROWS
            restyled || keys != shownKeys -> TILES
            else -> NONE
        }
    }
}
