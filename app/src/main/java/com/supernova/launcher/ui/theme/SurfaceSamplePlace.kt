package com.supernova.launcher.ui.theme

// Nebula: a rectangle in plain numbers, so a picture's layout
// (DrawerSampleLayout) is checked without a device.
internal class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2
    val centerY: Float get() = (top + bottom) / 2
}

// Nebula: how a surface sits in its small picture (SurfaceSampleView): its
// share of the width and height, from the left and the top, and its corners
// in dp.
internal enum class SurfaceSamplePlace(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val radius: Float
) {
    BAR(left = 0.08f, top = 0.34f, right = 0.92f, bottom = 0.66f, radius = 22f),
    DOCK(left = 0.05f, top = 0.42f, right = 0.95f, bottom = 0.94f, radius = 14f),

    // The open drawer and the pages like it: a sheet that runs off the foot.
    PAGE(left = 0f, top = 0.12f, right = 1f, bottom = 1.2f, radius = 14f),
    WINDOW(left = 0.14f, top = 0.12f, right = 0.86f, bottom = 0.88f, radius = 12f),
    COLUMN(left = 0.78f, top = 0.08f, right = 0.94f, bottom = 0.92f, radius = 10f),

    // Nebula: a feed card or a widget, wide and not as tall.
    CARD(left = 0.06f, top = 0.2f, right = 0.94f, bottom = 0.8f, radius = 16f),

    // One of Search by index's letter buttons.
    TILE(left = 0.3f, top = 0.18f, right = 0.7f, bottom = 0.82f, radius = 12f),

    // The whole screen: the home screen's tint over the wallpaper, Settings'
    // page.
    SCREEN(left = 0f, top = 0f, right = 1f, bottom = 1f, radius = 0f);

    fun area(width: Float, height: Float) = Box(width * left, height * top, width * right, height * bottom)

    companion object {
        // How tall the picture is drawn, in dp, wherever it is shown: what
        // stands on a plate is laid out for this height.
        const val HEIGHT_DP = 132

        // Every surface named, so a new one is placed on purpose rather
        // than drawn as a menu.
        fun of(surface: SurfaceId): SurfaceSamplePlace = when (surface) {
            SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR -> BAR
            SurfaceId.DOCK, SurfaceId.DRAWER_DOCK -> DOCK
            SurfaceId.DRAWER, SurfaceId.INDEX, SurfaceId.LIST_PANEL -> PAGE
            SurfaceId.LETTERS -> COLUMN
            SurfaceId.CARDS, SurfaceId.WIDGETS -> CARD
            SurfaceId.INDEX_TILE -> TILE
            SurfaceId.HOME, SurfaceId.SETTINGS -> SCREEN
            SurfaceId.FOLDER, SurfaceId.POPUP, SurfaceId.LIST_APPS -> WINDOW
        }
    }
}

// Nebula: where the open drawer's parts lie on its small picture, top down
// on the sheet: the search field, a row of apps over their names, then the
// tabs. sheet: the drawer's plate, which runs off the picture's foot; dp:
// one dp in pixels.
internal class DrawerSampleLayout(sheet: Box, dp: Float) {
    private val side = SIDE_DP * dp
    private val icon = ICON_DP * dp
    private val slot = (sheet.width - 2 * side) / COLUMNS
    private val appsTop = sheet.top + side + (FIELD_DP + GAP_DP) * dp

    val field = Box(sheet.left + side, sheet.top + side, sheet.right - side, sheet.top + side + FIELD_DP * dp)
    val apps: List<Box> = List(COLUMNS) { at ->
        val middle = sheet.left + side + slot * (at + HALF)
        Box(middle - icon / 2, appsTop, middle + icon / 2, appsTop + icon)
    }

    // The middle of the apps' names, and how tall they are in dp.
    val namesY = appsTop + icon + (NAME_GAP_DP + NAME_DP / 2) * dp
    val tabs = Box(field.left, namesY + TABS_GAP_DP * dp, field.right, namesY + (TABS_GAP_DP + TAB_DP) * dp)

    companion object {
        const val COLUMNS = 4
        const val NAME_DP = 8.5f
        private const val HALF = 0.5f
        private const val SIDE_DP = 8f
        private const val FIELD_DP = 20f
        private const val GAP_DP = 9f
        private const val ICON_DP = 22f
        private const val NAME_GAP_DP = 4f
        // From the names' middle to the tabs' top.
        private const val TABS_GAP_DP = 10.5f
        private const val TAB_DP = 20f
    }
}
