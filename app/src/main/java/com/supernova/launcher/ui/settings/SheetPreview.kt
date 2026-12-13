package com.supernova.launcher.ui.settings

import android.graphics.Color
import android.graphics.Outline
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.supernova.launcher.data.IconGlass
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SearchBarPlacement
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.preview.SettingsPreviewView
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a colour sheet's view of the surface on its page's preview, in
// place of the sample on the wallpaper (StyleStage): the real thing, the
// home screen's tint and blur over the whole wallpaper, the folder's on its
// window, the dock's at the screen's foot, a menu over its icons. A general
// style shows on its sample surface. show() redraws it from the sheet's
// edit: a new style rebuilds it, once a frame however fast a drag sends
// them; the rest (opacity, blur) only re-tints it.
class SheetPreview private constructor(
    private val view: SettingsPreviewView,
    private val kind: PreviewKind,
    private val viewModel: LauncherViewModel,
    private var boundStyle: StyleConfig,
    // The wallpaper behind a preview that draws none of its own (the
    // drawer's, which blurs all of it); null for the others.
    private val behind: BackdropDrawable?,
    // A kind's general style, on its sample surface (shownFor).
    private val general: Boolean
) {
    private var latest: LauncherPrefs? = null
    private val rebind = Runnable {
        latest?.let { prefs ->
            boundStyle = styleOf(prefs)
            view.bind(kind, prefs, viewModel)
        }
    }

    fun show(edit: LauncherPrefs) {
        val prefs = shownFor(edit, kind, general)
        latest = prefs
        behind?.strength = BackdropStrength.of(prefs, SurfaceId.DRAWER)
        if (styleOf(prefs) == boundStyle) {
            view.tick(prefs)
        } else {
            view.removeCallbacks(rebind)
            view.postOnAnimation(rebind)
        }
    }

    companion object {
        private const val RADIUS_DP = 20
        private const val TOP_DP = 12

        // The surfaces whose page preview stands in for the sample.
        private val KINDS = mapOf(
            SurfaceId.HOME to PreviewKind.HOME,
            SurfaceId.DOCK to PreviewKind.DOCK,
            SurfaceId.DRAWER to PreviewKind.DRAWER,
            SurfaceId.FOLDER to PreviewKind.FOLDER,
            // The Popup menu page's: the icons, one with its menu open.
            SurfaceId.POPUP to PreviewKind.ICON_ROW,
            SurfaceId.SEARCH_BAR to PreviewKind.SEARCH_BAR,
            SurfaceId.DRAWER_SEARCH_BAR to PreviewKind.DRAWER_SEARCH_BAR
        )

        // The preview put where stage is, which it hides; null for a
        // surface without one, which keeps its sample.
        fun over(
            stage: View,
            surface: SurfaceId,
            viewModel: LauncherViewModel,
            general: Boolean = false
        ): SheetPreview? {
            val kind = KINDS[surface] ?: return null
            val prefs = shownFor(viewModel.state.value.prefs, kind, general)
            val context = stage.context
            val view = SettingsPreviewView(context)
            view.clipChildren = false
            view.showsInks = general
            view.bind(kind, prefs, viewModel)
            val radius = context.dp(RADIUS_DP).toFloat()
            // The preview's frame: its rounded corners, and the wallpaper
            // where the preview has none.
            val frame = FrameLayout(context)
            frame.addView(view)
            val behind = if (kind == PreviewKind.DRAWER) wallpaper(frame, prefs) else null
            frame.background = behind
            frame.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, outline: Outline) =
                    outline.setRoundRect(0, 0, v.width, v.height, radius)
            }
            frame.clipToOutline = true
            val parent = stage.parent as ViewGroup
            parent.addView(
                frame, parent.indexOfChild(stage),
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = context.dp(TOP_DP) }
            )
            stage.visibility = View.GONE
            return SheetPreview(view, kind, viewModel, styleOf(prefs), behind, general)
        }

        // What the preview is rebuilt for. A general style's blur isn't: it
        // only re-tints, as a surface's own does.
        private fun styleOf(prefs: LauncherPrefs): StyleConfig =
            StyleConfig.decode(prefs.styleConfig).withoutBlurs()

        // The prefs the preview is drawn with: a surface that draws nothing
        // as it is set up gets a plain look, or the colours and the opacity
        // picked for it would have nothing to show on. The dock without its
        // background, for either style; the home search bar hidden, glass or
        // only an outline, for the general one, which other bars follow too.
        internal fun shownFor(prefs: LauncherPrefs, kind: PreviewKind, general: Boolean): LauncherPrefs = when {
            kind == PreviewKind.DOCK && prefs.dockBgStyle == DockBgStyle.NONE ->
                prefs.copy(dockBgStyle = DockBgStyle.ROUNDED)
            kind == PreviewKind.SEARCH_BAR && general -> SearchBarPrefs.withDesktopBar(prefs) { bar ->
                bar.copy(
                    placement = bar.placement.takeUnless {
                        SearchBarPlacement.fromName(it) == SearchBarPlacement.NONE
                    } ?: SearchBarPlacement.DOCK_BELOW.name,
                    glass = IconGlass.OFF.name,
                    wireframe = false
                )
            }
            else -> prefs
        }

        private fun wallpaper(frame: View, prefs: LauncherPrefs) =
            BackdropDrawable(SurfaceId.DRAWER, clearToo = true, unblurred = true).apply {
                setColor(Color.TRANSPARENT)
                strength = BackdropStrength.of(prefs, SurfaceId.DRAWER)
                stage = frame
                stageMap = BackdropDrawable.StageMap.CENTER
            }
    }
}
