package com.supernova.launcher.ui.settings

import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.LayerDrawable
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.graphics.drawable.toDrawable
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.preview.SettingsPreviewView
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a settings page's preview at the top of a colour sheet, where the
// sheet's sample (stage) was: its rounded corners, and the wallpaper behind
// a preview that draws none of its own (the drawer's, which blurs all of
// it). Shared by the surfaces' sheet (SheetPreview) and the single colours'
// (PagePreview).
internal class PreviewFrame(
    stage: View,
    private val kind: PreviewKind,
    prefs: LauncherPrefs,
    private val viewModel: LauncherViewModel,
    showsInks: Boolean = false,
    // Before each bind: the one folder or widget the page is for.
    private val dress: (SettingsPreviewView) -> Unit = {}
) {
    val view = SettingsPreviewView(stage.context)
    private val behind: BackdropDrawable?
    private val scrim = Color.TRANSPARENT.toDrawable()
    private var latest = prefs
    private val rebind = Runnable {
        dress(view)
        view.bind(kind, latest, viewModel)
    }

    init {
        val context = stage.context
        view.clipChildren = false
        view.showsInks = showsInks
        view.framed = true
        dress(view)
        view.bind(kind, prefs, viewModel)
        val radius = context.resources.getDimension(R.dimen.radius_card)
        val frame = FrameLayout(context)
        frame.addView(view)
        behind = if (kind in ON_DRAWER) wallpaper(frame) else null
        // The open drawer's dim over the wallpaper (DrawerController's scrim),
        // or the floating search window's backdrop (PreviewBehind), so the
        // sheet reads against the wallpaper as dark as it will.
        frame.background = behind?.let { LayerDrawable(arrayOf(it, scrim)) }
        frame.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) = outline.setRoundRect(0, 0, v.width, v.height, radius)
        }
        frame.clipToOutline = true
        val parent = stage.parent as ViewGroup
        parent.addView(
            frame, parent.indexOfChild(stage),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = context.dp(TOP_DP) }
        )
        stage.visibility = View.GONE
        blur(prefs)
    }

    // Re-tints it: an opacity, a blur.
    fun tick(prefs: LauncherPrefs) {
        blur(prefs)
        view.tick(prefs)
    }

    // Builds it again, once a frame however fast a drag sends changes.
    fun rebuild(prefs: LauncherPrefs) {
        blur(prefs)
        latest = prefs
        view.removeCallbacks(rebind)
        view.postOnAnimation(rebind)
    }

    private fun blur(prefs: LauncherPrefs) {
        behind?.strength = if (PreviewBehind.blurs(kind, prefs)) BackdropStrength.of(prefs, drawerSurface(kind)) else 0
        scrim.color = PreviewBehind.scrim(view.context, kind, prefs)
    }

    private fun wallpaper(frame: View) = BackdropDrawable(SurfaceId.DRAWER, clearToo = true, unblurred = true).apply {
        setColor(Color.TRANSPARENT)
        stage = frame
        stageMap = BackdropDrawable.StageMap.CENTER
    }

    companion object {
        private const val TOP_DP = 12

        // The previews that stand on the drawer, whose blur is the window's.
        val ON_DRAWER = setOf(PreviewKind.DRAWER, PreviewKind.INDEX, PreviewKind.SEARCH)

        // Which of the drawer's surfaces one of them shows.
        fun drawerSurface(kind: PreviewKind): SurfaceId =
            if (kind == PreviewKind.INDEX) SurfaceId.INDEX else SurfaceId.DRAWER
    }
}
