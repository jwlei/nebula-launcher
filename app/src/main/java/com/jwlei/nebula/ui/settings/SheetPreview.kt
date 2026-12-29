package com.jwlei.nebula.ui.settings

import android.view.View
import com.jwlei.nebula.data.IconGlass
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withIndex
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DrawerSearchShow
import com.jwlei.nebula.ui.IndexTileStyle
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.place
import com.jwlei.nebula.ui.withShown
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.generalOn

// Nebula: a colour sheet's view of the surface on its page's preview, in place
// of the sample on the wallpaper (StyleStage): the home screen's tint over the
// whole wallpaper, the folder's on its window, a menu over its icons. A
// general style shows on its sample surface. A new style rebuilds it, once a
// frame however fast a drag sends them; the rest (opacity, blur) only re-tints
// it.
class SheetPreview private constructor(
    private val frame: PreviewFrame,
    private val surface: SurfaceId,
    private var boundStyle: StyleConfig,
    // A kind's general style, on its sample surface (shownFor).
    private val general: Boolean
) {
    fun show(edit: LauncherPrefs) {
        val prefs = shownFor(edit, surface, general)
        val style = styleOf(prefs)
        if (style == boundStyle) {
            frame.tick(prefs)
        } else {
            boundStyle = style
            frame.rebuild(prefs)
        }
    }

    // Nebula: builds it again whatever changed: one widget's look, kept
    // outside the prefs, was saved.
    fun rebuild(edit: LauncherPrefs) {
        val prefs = shownFor(edit, surface, general)
        boundStyle = styleOf(prefs)
        frame.rebuild(prefs)
    }

    companion object {
        // The surfaces whose page preview stands in for the sample.
        private val KINDS = mapOf(
            SurfaceId.HOME to PreviewKind.HOME,
            SurfaceId.DOCK to PreviewKind.DOCK,
            SurfaceId.DRAWER to PreviewKind.DRAWER,
            SurfaceId.FOLDER to PreviewKind.FOLDER,
            // The Popup menu page's: the icons, one with its menu open.
            SurfaceId.POPUP to PreviewKind.ICON_ROW,
            SurfaceId.SEARCH_BAR to PreviewKind.SEARCH_BAR,
            // On the drawer it is in.
            SurfaceId.DRAWER_SEARCH_BAR to PreviewKind.DRAWER,
            SurfaceId.INDEX to PreviewKind.INDEX,
            SurfaceId.INDEX_TILE to PreviewKind.INDEX,
            SurfaceId.LETTERS to PreviewKind.LIST,
            SurfaceId.LIST_PANEL to PreviewKind.LIST,
            SurfaceId.LIST_APPS to PreviewKind.LIST,
            // On the drawer it is in.
            SurfaceId.DRAWER_DOCK to PreviewKind.DRAWER,
            SurfaceId.WIDGETS to PreviewKind.WIDGETS,
            // Nebula: the feed's cards, on its shade under its bar.
            SurfaceId.CARDS to PreviewKind.FEED
        )

        // The preview put where stage is, which it hides; null for a
        // surface without one, which keeps its sample.
        // item: one folder's or widget's own colours, which show that one
        // in place of the sample, as its page's preview does.
        fun over(
            stage: View,
            surface: SurfaceId,
            viewModel: LauncherViewModel,
            general: Boolean = false,
            item: StylePickerSheet.ItemPreview? = null
        ): SheetPreview? {
            val kind = KINDS[surface] ?: return null
            // A general style's from the first frame, as the sheet's edit
            // shows it (StylePickerSheet.candidatePrefs).
            val now = viewModel.state.value.prefs.let {
                if (item != null) return@let item.shown(it, null)
                if (!general) return@let it
                it.withStyle { generalOn(surface) }
            }
            val prefs = shownFor(now, surface, general)
            val frame = PreviewFrame(stage, kind, prefs, viewModel, showsInks = general) { view ->
                view.widget = item?.widget
                view.folder = item?.folder?.invoke()
            }
            return SheetPreview(frame, surface, styleOf(prefs), general)
        }

        // What the preview is rebuilt for. A general style's blur isn't: it
        // only re-tints, as a surface's own does.
        private fun styleOf(prefs: LauncherPrefs): StyleConfig =
            StyleConfig.decode(prefs.colors.styleConfig).withoutBlurs()

        // The prefs the preview is drawn with: a surface that draws nothing as
        // it is set up gets a plain look, or the colours and the opacity
        // picked for it would have nothing to show on. The home search bar
        // only for the general style, which other bars follow too.
        internal fun shownFor(prefs: LauncherPrefs, surface: SurfaceId, general: Boolean): LauncherPrefs = when {
            surface == SurfaceId.DOCK && prefs.dock.dockBgStyle == DockBgStyle.NONE ->
                prefs.withDock { copy(dockBgStyle = DockBgStyle.ROUNDED) }
            surface == SurfaceId.SEARCH_BAR && general -> SearchBarPrefs.withDesktopBar(prefs) { bar ->
                bar.copy(
                    placement = bar.place.name,
                    glass = IconGlass.OFF.name,
                    wireframe = false
                )
            }
            surface == SurfaceId.DRAWER_SEARCH_BAR ->
                SearchBarPrefs.withDrawerBar(prefs) { it.withShown(true) }.let {
                    if (it.drawer.drawerSearchShow.field) it else it.withDrawer {
                        copy(drawerSearchShow = DrawerSearchShow.BAR)
                    }
                }
            surface == SurfaceId.INDEX_TILE -> prefs.withIndex { copy(indexTileStyle = IndexTileStyle.FILLED) }
            else -> prefs
        }
    }
}
