package com.jwlei.nebula.data

import com.jwlei.nebula.widget.FolderWidgetSettings.HeaderAt
import kotlinx.serialization.Serializable

// Nebula: one folder's own way of opening, set in its Edit sheet, over the
// Folder settings. A home folder keeps it on its item (LauncherItem.folderLook),
// a drawer folder by its group's id (DrawerExtras.folderLooks); one moved or
// copied to the other takes it along. Null in a field follows the setting.
@Serializable
data class FolderLook(
    val open: FolderOpen? = null,
    // STATIC only: the edge the card keeps as it holds more rows; null
    // follows the Folders page's (the bottom, unless it says).
    val grow: FolderGrow? = null,
    // A card's: over the icon (ON_ICON) or one row away from the finger
    // (AWAY, or null on the Folders page). UP and DOWN, always the row above
    // or below, are no longer offered but still read and followed.
    val direction: FolderDirection? = null,
    // Its own columns, and at most this many rows before it scrolls; null
    // follows the Folder settings'. As stored: read by columnsSet and
    // rowsSet, which know Auto and hold a number to what can be set.
    val columns: Int? = null,
    val rows: Int? = null,
    // No longer used: a folder's panel is the Folder settings' or its own
    // colors (style). Kept so a look stored with it still reads.
    val background: Boolean? = null,
    // Its own colours, opacity (alpha) and blur, corner radius and border,
    // over the Folder style; null follows it (FolderOwnStyle).
    val style: com.jwlei.nebula.ui.theme.SurfaceStyle? = null,
    // Nebula (F2): the rest of the Folders page a folder can have its own
    // of, each null to follow it. FolderLooks.prefs puts them in place.
    val paddingH: Int? = null,
    val paddingV: Int? = null,
    val marginH: Int? = null,
    val marginV: Int? = null,
    val iconScale: Float? = null,
    val matchIcons: Boolean? = null,
    val labels: Boolean? = null,
    // Each of its parts null to follow the Folders page's.
    val labelStyle: com.jwlei.nebula.ui.LabelOverride? = null,
    val closeOnLaunch: Boolean? = null,
    val showName: Boolean? = null,
    val showCount: Boolean? = null,
    val scroll: com.jwlei.nebula.ui.FolderScroll? = null,
    // Where the name goes on the card (ui/FolderNamePlace); null follows the
    // Folders page's (DrawerExtras.folderNameAt).
    val nameAt: HeaderAt? = null,
    // With Swipe to open folder on, what its icon shows until it has one of
    // its own; null follows the Folders page's (folderPage), and there it is
    // the first app (FolderLooks.swipeIcon).
    val swipeIcon: SwipeIcon? = null,
    // Whether its icon has a background behind its apps; null follows the
    // Folders page's (DrawerExtras.folderIconPlate).
    val iconPlate: Boolean? = null,
    // How its icon arranges its apps; null follows the Folders page's.
    val iconApps: FolderArrangement? = null,
    // How large it draws them, in percent (ui/FolderAppSize); null follows
    // the Folders page's (DrawerExtras.folderAppSize).
    val iconAppSize: Int? = null,
    // Which side of its icon an app's label is on; null follows the page's.
    val labelAt: com.jwlei.nebula.ui.FolderLabelAt? = null
) {
    // Null while it follows, AUTO for Auto whatever the Folders page says.
    val columnsSet: Int? get() = columns?.coerceIn(AUTO, GridLimits.FOLDER_COLUMNS_BIG)
    val rowsSet: Int? get() = rows?.let { if (it in 1 until ROWS_FIT) it.coerceAtMost(ROWS_MAX) else AUTO }

    fun withRows(set: Int?): FolderLook = copy(rows = if (set == AUTO) ROWS_FIT else set)

    val isDefault: Boolean get() = this == FolderLook()

    // The edge a static card grows from, or an immersive one's contents;
    // unset, the one each always opened with.
    val growEdge: FolderGrow get() = grow ?: if (open == FolderOpen.IMMERSIVE) FolderGrow.CENTER else FolderGrow.BOTTOM

    // Whether it opens a way that has an edge to grow from.
    val grows: Boolean get() = open == FolderOpen.STATIC || open == FolderOpen.IMMERSIVE

    // How a folder opens: its own way, else the Folders page's (F3).
    fun over(page: FolderLook): FolderLook = copy(
        open = open ?: page.open,
        grow = grow ?: page.grow,
        direction = direction ?: page.direction,
        columns = columnsSet ?: page.columnsSet,
        rows = (rowsSet ?: page.rowsSet)?.takeIf { it != AUTO },
        swipeIcon = swipeIcon ?: page.swipeIcon
    )

    // Full screen or a card: the setting's, unless this folder says.
    // Immersive is full screen too, its card the whole screen.
    fun mode(setting: com.jwlei.nebula.ui.FolderMode): com.jwlei.nebula.ui.FolderMode = when (open) {
        null -> setting
        FolderOpen.FULL_SCREEN, FolderOpen.IMMERSIVE -> com.jwlei.nebula.ui.FolderMode.IMMERSIVE
        else -> com.jwlei.nebula.ui.FolderMode.WINDOW
    }

    val fillsScreen: Boolean get() = open == FolderOpen.IMMERSIVE

    // Folder settings' Centered, for a folder that opens as their card: in
    // one spot for its row (SAME_ROW, which no folder is given of its own).
    fun centred(setting: com.jwlei.nebula.ui.FolderMode, on: Boolean): FolderLook {
        val asCard = open == FolderOpen.WINDOW ||
            (open == null && setting == com.jwlei.nebula.ui.FolderMode.WINDOW)
        return if (on && asCard) copy(open = FolderOpen.SAME_ROW) else this
    }

    // Opened with no icon to be beside (a gesture, the Home button, a search
    // result): a card is in the middle of the screen. One with a place of its
    // own (STATIC), or the whole screen, stays there.
    fun withoutIcon(setting: com.jwlei.nebula.ui.FolderMode): FolderLook {
        val asCard = mode(setting) == com.jwlei.nebula.ui.FolderMode.WINDOW && open != FolderOpen.STATIC
        return if (asCard) copy(open = FolderOpen.STATIC, grow = FolderGrow.CENTER) else this
    }

    companion object {
        // Of columns, as many as suit its apps; of rows, as many as fit.
        const val AUTO = 0

        // The most rows a folder can be set to show.
        const val ROWS_MAX = 8

        // Auto rows as stored, more than any screen has room for: a build that
        // knows only numbers (a backup restored there) shows as many as fit
        // too, where 0 left it a card with no room for its apps. Columns need
        // none of this, 0 being Auto to every build.
        private const val ROWS_FIT = 99

        // A look stored before its grow edge could follow wrote the bottom
        // edge whatever it opened as: that is following, unless it is static.
        fun of(look: FolderLook?): FolderLook = when {
            look == null -> FolderLook()
            look.grow == FolderGrow.BOTTOM && !look.grows -> look.copy(grow = null)
            else -> look
        }

        // Null for one that follows the settings, so nothing is stored.
        fun orNull(look: FolderLook): FolderLook? = look.takeUnless { it.isDefault }
    }
}

// What a swipe-to-open folder's icon shows: the app a tap opens, as if it
// were that app, or its apps, as any folder's.
@Serializable
enum class SwipeIcon {
    FIRST_APP,
    PREVIEW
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
    SAME_ROW,

    // Immersive full screen: as FULL_SCREEN, but the card is the whole
    // screen, edge to edge and under the bars, so its colour and opacity
    // are the background (opaque black blacks the screen out).
    IMMERSIVE
}

// A card's side of its icon.
@Serializable
enum class FolderDirection {
    UP,
    DOWN,

    // Over its icon, centred on it: the icon is under the card and the finger.
    ON_ICON,

    // Nebula: one row away from the finger, as null, said by a folder of its
    // own over a Folders page set to ON_ICON (its null follows the page).
    AWAY
}

@Serializable
enum class FolderGrow {
    TOP,
    CENTER,
    BOTTOM
}
