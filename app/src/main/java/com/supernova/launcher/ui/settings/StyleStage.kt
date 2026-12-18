package com.supernova.launcher.ui.settings

import android.app.WallpaperManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.graphics.ColorUtils
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the sample of a style sheet (sheet_style_picker's strip) standing
// on the wallpaper as the surface does on the home screen: the picture
// Backdrop keeps, unblurred, else the wallpaper's colours. Shared by the
// Style sheet (StyleSheetBackdrop) and the Blur panel's sheet.
class StyleStage(
    private val context: Context,
    binding: SheetStylePickerBinding,
    // The part of the screen the stage stands for.
    private val stageMap: BackdropDrawable.StageMap = BackdropDrawable.StageMap.CENTER
) {

    // The frame round the sample, where the strip was.
    val view = FrameLayout(context)

    init {
        val strip = binding.stripSurface
        val parent = strip.parent as ViewGroup
        val index = parent.indexOfChild(strip)
        val params = strip.layoutParams as ViewGroup.MarginLayoutParams
        parent.removeView(strip)
        val inset = context.dp(STAGE_INSET_DP)
        // Rounded by its first layer's outline, the picture clipped to it.
        // The picture is a layer, and finds the view it draws on through it.
        view.background = LayerDrawable(arrayOf(fallback(), wallpaper()))
        view.setPadding(inset, inset, inset, inset)
        view.clipToOutline = true
        view.addView(strip, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, params.height))
        parent.addView(
            view, index,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = params.topMargin }
        )
    }

    // A sample's backdrop placed on this stage: its part of the wallpaper is
    // where the sample would be on the screen.
    fun backdrop(drawable: BackdropDrawable): BackdropDrawable = drawable.also {
        it.stage = view
        it.stageMap = stageMap
    }

    // The wallpaper as taken, unblurred, standing for the screen round the
    // surface: the sample on it is in its place on the home screen.
    private fun wallpaper() = BackdropDrawable(SurfaceId.HOME, clearToo = true, unblurred = true).apply {
        setColor(Color.TRANSPARENT)
        strength = 0
        stage = view
        stageMap = this@StyleStage.stageMap
    }

    // Before there is a picture: the wallpaper's own colours, top to bottom.
    private fun fallback(): GradientDrawable {
        val colors = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        val top = colors?.primaryColor?.toArgb() ?: context.getColor(R.color.background)
        val bottom = colors?.secondaryColor?.toArgb() ?: top
        return GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom)).apply {
            cornerRadius = context.dp(STAGE_RADIUS_DP).toFloat()
        }
    }

    companion object {
        private const val OPAQUE = 0xFF shl 24
        private const val HALF = 0.5
        private const val STAGE_INSET_DP = 16
        private const val STAGE_RADIUS_DP = 20

        // A style sheet as the settings pages are: their colour, solid.
        // Every colour picker goes through here: each opens as a full page
        // (Sheets.fullPage) in the settings page's colour.
        fun paintSheet(context: Context, dialog: BottomSheetDialog, prefs: LauncherPrefs) {
            com.supernova.launcher.ui.Sheets.fullPage(dialog)
            val page = sheetPage(context, prefs)
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?.backgroundTintList = ColorStateList.valueOf(page)
            // Its text in the settings' ink where the theme's doesn't read on it.
            com.supernova.launcher.ui.theme.SettingsInk.followSheet(
                dialog, page, com.supernova.launcher.ui.theme.SettingsColors.scheme(context, prefs)
            )
            // Nebula: the clock and status icons over the page read on it.
            // The sheet's window says nothing of them otherwise, and before
            // Android 15 they then stayed white on a pale sheet.
            dialog.window?.let { window ->
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                    .isAppearanceLightStatusBars = darkIconsOn(page)
            }
        }

        // Dark status icons on this page, as SettingsActivity has them on its own.
        fun darkIconsOn(page: Int): Boolean =
            com.supernova.launcher.ui.theme.ContrastRatio.luminance(page or OPAQUE) > HALF

        // The colour a style sheet's page is painted (paintSheet).
        fun sheetPage(context: Context, prefs: LauncherPrefs): Int = ColorUtils.compositeColors(
            Styles.resolve(context, prefs).of(SurfaceId.SETTINGS).surface,
            context.getColor(R.color.settingsPage) or OPAQUE
        )
    }
}
