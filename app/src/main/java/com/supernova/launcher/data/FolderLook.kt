package com.supernova.launcher.data

import kotlinx.serialization.Serializable

// Nebula: one folder's own way of opening, set in its Edit sheet, over the
// Folder settings every folder follows. Kept on the folder itself
// (LauncherItem.folderLook on Home, DrawerGroup.folderLook in the drawer).
// Null in a field follows the setting.
@Serializable
data class FolderLook(
    val open: FolderOpen? = null,
    // STATIC only: the edge the card keeps as it holds more rows.
    val grow: FolderGrow = FolderGrow.BOTTOM,
    // A card's: the row above its icon or below it; null away from the finger.
    val direction: FolderDirection? = null,
    // Its own columns, and at most this many rows before it scrolls; null
    // follows the Folder settings' columns and shows as many rows as fit.
    val columns: Int? = null,
    val rows: Int? = null,
    // No longer used: a folder's panel is the Folder settings' or its own
    // colors (style). Kept so a look stored with it still reads.
    val background: Boolean? = null,
    // Its own colours, opacity (alpha) and blur, over the Folder style;
    // null follows it (FolderOwnStyle).
    val style: com.supernova.launcher.ui.theme.SurfaceStyle? = null
) {
    val isDefault: Boolean get() = this == FolderLook()

    // Full screen or a card: the setting's, unless this folder says.
    fun mode(setting: com.supernova.launcher.ui.FolderMode): com.supernova.launcher.ui.FolderMode = when (open) {
        null -> setting
        FolderOpen.FULL_SCREEN -> com.supernova.launcher.ui.FolderMode.IMMERSIVE
        else -> com.supernova.launcher.ui.FolderMode.WINDOW
    }

    // Folder settings' Centered, for a folder that opens as their card: in
    // one spot for its row (SAME_ROW, which no folder is given of its own).
    fun centred(setting: com.supernova.launcher.ui.FolderMode, on: Boolean): FolderLook {
        val asCard = open == FolderOpen.WINDOW ||
            (open == null && setting == com.supernova.launcher.ui.FolderMode.WINDOW)
        return if (on && asCard) copy(open = FolderOpen.SAME_ROW) else this
    }

    companion object {
        // What a folder with none stored follows: the settings.
        fun of(look: FolderLook?): FolderLook = look ?: FolderLook()

        // Null for one that follows the settings, so nothing is stored.
        fun orNull(look: FolderLook): FolderLook? = look.takeUnless { it.isDefault }
    }
}

// Where an opened folder sits.
@Serializable
enum class FolderOpen {
    // A card on the row above or below its icon, centred on the icon.
    WINDOW,

    // Over the whole screen (FolderMode.IMMERSIVE).
    FULL_SCREEN,

    // Always in one place on the screen, growing from one edge (FolderGrow).
    STATIC,

    // On the row above or below, centred on the screen, so every folder of
    // one row opens in the same spot: Folder settings' Centered, never a
    // folder's own (one stored before is still read).
    SAME_ROW
}

// A card's side of its icon.
@Serializable
enum class FolderDirection {
    UP,
    DOWN
}

@Serializable
enum class FolderGrow {
    TOP,
    CENTER,
    BOTTOM
}
