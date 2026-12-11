package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.settings.EnumLabels
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceGroup

// Nebula: the Theme page's preview. Each kind's general style on a sample
// standing on the wallpaper, drawn as if its sample surface followed it:
// a search bar at the top, a menu in the middle and a panel at the foot,
// each named by its kind, its text in the style's text colour and a dot in
// its accent.
internal class ThemeSamples(private val context: Context, private val stage: View) {

    private class Sample(val group: SurfaceGroup, val plate: View, val label: TextView, val dot: GradientDrawable) {
        val shape = BackdropDrawable(group.sample)
    }

    private val density = context.resources.displayMetrics.density
    private val samples = mutableListOf<Sample>()

    // The column of samples, to add to the preview.
    fun build(): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val pad = dp(PAD_DP)
        setPadding(pad, pad, pad, pad)
        addView(sample(SurfaceGroup.BARS, BAR_RADIUS_DP), params(BAR_HEIGHT_DP, 0, MATCH))
        addView(sample(SurfaceGroup.WINDOWS, MENU_RADIUS_DP), params(MENU_HEIGHT_DP, GAP_DP, dp(MENU_WIDTH_DP)))
        addView(sample(SurfaceGroup.PANELS, PANEL_RADIUS_DP), params(PANEL_HEIGHT_DP, GAP_DP, MATCH))
    }

    fun tick(prefs: LauncherPrefs) {
        // Each sample surface as if it followed its general style.
        val config = SurfaceGroup.entries
            .fold(StyleConfig.decode(prefs.styleConfig)) { c, g -> c.withOwn(g.sample, false) }
        val general = prefs.copy(styleConfig = config.encode())
        val styles = Styles.resolve(context, general)
        samples.forEach { sample ->
            val resolved = styles.of(sample.group.sample)
            sample.shape.setColor(surfaceColor(sample.group, resolved, prefs))
            sample.shape.strength = BackdropStrength.of(general, sample.group.sample)
            SurfaceBorder.apply(sample.plate, resolved.outline, density)
            sample.label.setTextColor(resolved.text)
            sample.dot.setColor(resolved.accent)
        }
    }

    // The home bar draws its own opacity unless its style sets one.
    private fun surfaceColor(
        group: SurfaceGroup,
        resolved: com.supernova.launcher.ui.theme.ResolvedSurface,
        prefs: LauncherPrefs
    ): Int {
        if (group != SurfaceGroup.BARS || resolved.styledAlpha != null) return resolved.surface
        val alpha = (SearchBarConfig.decode(prefs.searchBarConfig).desktop.alpha.coerceIn(0f, 1f) * ALPHA_MAX).toInt()
        return (alpha shl ALPHA_SHIFT) or (resolved.surface and RGB)
    }

    private fun sample(group: SurfaceGroup, radiusDp: Int): View {
        val label = TextView(context).apply {
            setText(EnumLabels.of(group))
            textSize = LABEL_SP
            maxLines = 1
        }
        val dot = GradientDrawable().apply { shape = GradientDrawable.OVAL }
        val plate = FrameLayout(context).apply {
            val pad = dp(PLATE_PAD_DP)
            setPadding(pad, 0, pad, 0)
            addView(label, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER_VERTICAL or Gravity.START))
            addView(
                View(context).apply { background = dot },
                FrameLayout.LayoutParams(dp(DOT_DP), dp(DOT_DP), Gravity.CENTER_VERTICAL or Gravity.END)
            )
        }
        val sample = Sample(group, plate, label, dot)
        sample.shape.cornerRadius = dp(radiusDp).toFloat()
        sample.shape.stage = stage
        sample.shape.stageMap = BackdropDrawable.StageMap.CENTER
        plate.background = sample.shape
        samples += sample
        return plate
    }

    private fun params(heightDp: Int, topDp: Int, width: Int) =
        LinearLayout.LayoutParams(width, dp(heightDp)).apply { topMargin = dp(topDp) }

    private fun dp(value: Int): Int = (value * density).toInt()

    private companion object {
        const val PAD_DP = 16
        const val GAP_DP = 14
        const val PLATE_PAD_DP = 16
        const val DOT_DP = 10
        const val BAR_HEIGHT_DP = 44
        const val BAR_RADIUS_DP = 22
        const val MENU_HEIGHT_DP = 56
        const val MENU_WIDTH_DP = 220
        const val MENU_RADIUS_DP = 16
        const val PANEL_HEIGHT_DP = 64
        const val PANEL_RADIUS_DP = 24
        const val LABEL_SP = 14f
        const val ALPHA_MAX = 255
        const val ALPHA_SHIFT = 24
        const val RGB = 0x00FFFFFF
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP = FrameLayout.LayoutParams.WRAP_CONTENT
    }
}
