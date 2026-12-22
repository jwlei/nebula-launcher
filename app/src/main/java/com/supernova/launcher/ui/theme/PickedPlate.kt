package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.IconGlass
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.SearchBarConfig

// Nebula: the text of a menu, a search bar or a dock on a Background picked
// for it with no text color picked: dark on a light one and light on a dark
// one, as the drawer's and the cards' is. These kept the theme's text, or the
// wallpaper's, so a pale menu by night had white text. With no Background
// picked they keep it still: Material You's tones and the Themed icons' come
// with a text of their own (MaterialSurfaces.dress, ThemedColors.barStyle).
object PickedPlate {

    // The rest read their text off their color already (Styles.resolve).
    val SURFACES = setOf(
        SurfaceId.POPUP, SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.DOCK, SurfaceId.DRAWER_DOCK
    )

    // The text for the surface's color and effective alpha, as Styles.resolve
    // asks for it; null, there or here, leaves it the default.
    fun textFor(
        config: StyleConfig,
        prefs: LauncherPrefs,
        id: SurfaceId,
        night: Boolean,
        onWallpaper: Int
    ): ((surfaceBase: Int, alpha: Float) -> Int?)? {
        val style = MaterialOverrides.worn(config, id).inMode(night)
        val plateAlone = !style.surface.isDefault && style.text.isDefault
        if (id !in SURFACES || !plateAlone) return null
        return { base, alpha -> text(base, shown(prefs, id, style.alpha, alpha), onWallpaper) }
    }

    // Under half of it what lies behind shows as much as the Background does,
    // the same bound as Material You's: a preset's faint dock keeps its text.
    private fun text(background: Int, shown: Float, onWallpaper: Int): Int? =
        if (shown < MaterialSurfaces.INK_MIN_ALPHA) {
            null
        } else {
            Contrast.readableOn(background, Styles.DARK_TEXT, onWallpaper)
        }

    // How solid the Background is drawn: not at all on a glass or outlined
    // bar, or on the drawer's dock without its panel. The home bar has an
    // opacity of its own while its style sets none (SearchBarView). The home
    // dock's text is only read where its panel is on (LabelStyler).
    private fun shown(prefs: LauncherPrefs, id: SurfaceId, styled: Float?, alpha: Float): Float {
        val bars = SearchBarConfig.decode(prefs.searchBarConfig)
        return when (id) {
            SurfaceId.SEARCH_BAR ->
                (styled ?: bars.desktop.alpha).takeIf { !bars.desktop.wireframe && isPlain(bars.desktop.glass) }
            SurfaceId.DRAWER_SEARCH_BAR -> alpha.takeIf { bars.drawer.filled && isPlain(bars.drawer.glass) }
            SurfaceId.DRAWER_DOCK -> alpha.takeIf { DrawerExtras.of(prefs).dock.background }
            else -> alpha
        } ?: 0f
    }

    private fun isPlain(glass: String): Boolean = IconGlass.fromName(glass) == IconGlass.OFF
}
