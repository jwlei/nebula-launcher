package com.supernova.launcher.ui.settings

import android.graphics.Outline
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.LinearLayout
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.preview.SettingsPreviewView
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a colour sheet's view of the surface on its page's preview, in
// place of the sample on the wallpaper (StyleStage): the home screen's tint
// and blur over the whole wallpaper, the folder's on its window, the dock's
// at the screen's foot. show() redraws it from the sheet's edit.
class SheetPreview private constructor(private val view: SettingsPreviewView) {

    fun show(prefs: LauncherPrefs) = view.tick(prefs)

    companion object {
        private const val RADIUS_DP = 20
        private const val TOP_DP = 12

        // The surfaces whose page preview stands in for the sample.
        private val KINDS = mapOf(
            SurfaceId.HOME to PreviewKind.HOME,
            SurfaceId.DOCK to PreviewKind.DOCK,
            SurfaceId.FOLDER to PreviewKind.FOLDER,
            SurfaceId.SEARCH_BAR to PreviewKind.SEARCH_BAR,
            SurfaceId.DRAWER_SEARCH_BAR to PreviewKind.DRAWER_SEARCH_BAR
        )

        // The preview put where stage is, which it hides; null for a
        // surface without one, which keeps its sample.
        fun over(stage: View, surface: SurfaceId, viewModel: LauncherViewModel): SheetPreview? {
            val kind = KINDS[surface] ?: return null
            val context = stage.context
            val view = SettingsPreviewView(context)
            view.clipChildren = false
            view.bind(kind, viewModel.state.value.prefs, viewModel)
            val radius = context.dp(RADIUS_DP).toFloat()
            view.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, outline: Outline) =
                    outline.setRoundRect(0, 0, v.width, v.height, radius)
            }
            view.clipToOutline = true
            val parent = stage.parent as ViewGroup
            parent.addView(
                view, parent.indexOfChild(stage),
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = context.dp(TOP_DP) }
            )
            stage.visibility = View.GONE
            return SheetPreview(view)
        }
    }
}
