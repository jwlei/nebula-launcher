package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.graphics.withClip
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LabelShadow
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.WallpaperLabels
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.settings.EnumLabels
import com.supernova.launcher.ui.settings.PreviewKind
import com.supernova.launcher.ui.theme.AccentTheme
import com.supernova.launcher.ui.theme.SampleCorners
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.ThemedColors
import com.supernova.launcher.ui.theme.generalOn

// Nebula: the Theme page's preview. One rounded box, as wide as the cards
// under it, filled with the wallpaper (WallpaperBox), and each kind's
// general style on a sample standing on it, drawn as if its sample surface
// followed it, lying as they do on the home screen: the panels' sample is
// the dock, at the foot, the search bar over it and a window or menu above,
// each on the wallpaper, so a see-through one shows what it is really read
// on. Each is named by its kind, its text in the style's text colour and a
// dot in its accent, and a tap on one opens its kind's style (onSample). A
// pill in its corner shows the styles by day or by night (ChoicePill).
internal class ThemeSamples(
    private val context: Context,
    private val stage: View,
    private val onSample: ((SurfaceGroup) -> Unit)? = null,
    // In a colour sheet's frame (PreviewFrame), in a window of its own: the
    // box is the frame's width, and there is no wallpaper under that window
    // to clear to.
    private val framed: Boolean = false
) {

    private class Sample(val group: SurfaceGroup, val plate: View, val label: TextView, val dot: GradientDrawable) {
        val shape = BackdropDrawable(group.sample)
    }

    private val density = context.resources.displayMetrics.density
    private val samples = mutableListOf<Sample>()
    private var lastPrefs: LauncherPrefs? = null
    // Light | Dark, the mode the samples are shown in.
    private val mode = ChoicePill(context).apply {
        labels(context.getString(R.string.theme_light), context.getString(R.string.theme_dark))
        describe = { night ->
            val shown = context.getString(if (night) R.string.theme_dark else R.string.theme_light)
            context.getString(R.string.theme_preview_mode, shown)
        }
        showsSecond = night()
        onToggle = { night: Boolean ->
            flipped = night != ThemedColors.isNight(context)
            lastPrefs?.let(::tick)
        }
    }

    // Shown in the other mode than Settings' own, by its pill.
    private fun night(): Boolean = ThemedColors.isNight(context) != flipped

    // The box and its samples, to add to the preview. It reaches out
    // through the preview's side padding to the cards' gutter.
    fun build(): View = WallpaperBox(context, dp(BOX_RADIUS_DP).toFloat(), clears = !framed).apply {
        val pad = dp(PAD_DP)
        setPadding(pad, pad, pad, pad)
        // The pill lies over the padding, which a view group otherwise
        // cuts its children at.
        clipToPadding = false
        // The picture taken of the wallpaper, where there is one, over the
        // window's own wallpaper the box shows through.
        background = BackdropDrawable(SurfaceId.HOME, clearToo = true, unblurred = true).apply {
            setColor(Color.TRANSPARENT)
            strength = 0
            stage = this@ThemeSamples.stage
            stageMap = BackdropDrawable.StageMap.CENTER
            cornerRadius = dp(BOX_RADIUS_DP).toFloat()
        }
        layoutParams = FrameLayout.LayoutParams(MATCH, dp(BOX_HEIGHT_DP)).apply {
            val reach = context.resources.getDimensionPixelSize(R.dimen.settings_gutter)
            marginStart = if (framed) 0 else reach - stage.paddingStart
            marginEnd = if (framed) 0 else reach - stage.paddingEnd
        }
        // Bottom up, as the home screen stacks them: the dock, the bar over
        // it, a window above.
        addView(
            sample(SurfaceGroup.PANELS, 0),
            FrameLayout.LayoutParams(MATCH, dp(DOCK_HEIGHT_DP), Gravity.BOTTOM)
        )
        addView(
            sample(SurfaceGroup.BARS, 0),
            FrameLayout.LayoutParams(MATCH, dp(BAR_HEIGHT_DP), Gravity.BOTTOM)
                .apply { bottomMargin = dp(DOCK_HEIGHT_DP + GAP_DP) }
        )
        addView(
            sample(SurfaceGroup.WINDOWS, MENU_RADIUS_DP),
            FrameLayout.LayoutParams(dp(MENU_WIDTH_DP), dp(MENU_HEIGHT_DP), Gravity.TOP or Gravity.CENTER_HORIZONTAL)
                .apply { topMargin = dp(MENU_TOP_DP) }
        )
        // In the box's corner, over its padding.
        addView(
            mode,
            FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.END).apply {
                topMargin = -pad
                marginEnd = dp(PILL_END_DP) - pad
            }
        )
    }

    // Clears its rounded self to the window's wallpaper before drawing, as
    // PreviewPane clears the pinned card: the settings window shows the
    // wallpaper under itself, and nothing between here and it draws into a
    // layer of its own.
    private class WallpaperBox(context: Context, private val radius: Float, private val clears: Boolean) :
        FrameLayout(context) {
        private val hole = Path()
        private val bounds = RectF()

        override fun draw(canvas: Canvas) {
            bounds.set(0f, 0f, width.toFloat(), height.toFloat())
            hole.reset()
            hole.addRoundRect(bounds, radius, radius, Path.Direction.CW)
            if (clears) canvas.withClip(hole) { drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR) }
            super.draw(canvas)
        }
    }

    fun tick(prefs: LauncherPrefs) {
        lastPrefs = prefs
        // Each sample surface as if it followed its general style, without
        // a border of its own over it (generalOn).
        val config = SurfaceGroup.entries
            .fold(StyleConfig.decode(prefs.styleConfig)) { c, g -> c.generalOn(g.sample) }
        val general = prefs.copy(styleConfig = config.encode())
        // In the mode the pill shows, as the launcher draws them then.
        val night = night()
        val shown = if (night == ThemedColors.isNight(context)) context else ThemedColors.inMode(context, night)
        val styles = Styles.resolve(shown, general)
        mode.colors = ChoicePill.Colors(PILL_PLATE, Color.WHITE, PILL_MUTED, AccentTheme.settingsColor(context, prefs))
        samples.forEach { sample ->
            // Nebula: the dock's and the home bar's corners as they are set,
            // scaled to these (SampleCorners, as a preset's card has them).
            when (sample.group) {
                SurfaceGroup.PANELS ->
                    sample.shape.cornerRadius = SampleCorners.dockDp(prefs, DOCK_HEIGHT_DP.toFloat()) * density
                SurfaceGroup.BARS -> sample.shape.cornerRadius = SampleCorners.barDp(
                    SearchBarConfig.decode(prefs.searchBarConfig).desktop.radius, BAR_HEIGHT_DP.toFloat()
                ) * density
                else -> Unit
            }
            val resolved = styles.of(sample.group.sample)
            val surface = surfaceColor(sample.group, resolved, prefs)
            sample.shape.setColor(surface)
            sample.shape.strength = BackdropStrength.of(general, sample.group.sample)
            SurfaceBorder.apply(sample.plate, resolved.outline, density)
            sample.label.setTextColor(labelColor(sample.group, resolved, surface))
            sample.dot.setColor(resolved.accent)
        }
    }

    // Nebula: the dock lies straight on the wallpaper, so a see-through one
    // names itself as the home screen's labels are drawn (WallpaperLabels):
    // dark on a pale wallpaper. Not on the dark sample shown in its place
    // (SampleLabel). The bar and the window name themselves in their text,
    // as they draw it.
    private fun labelColor(
        group: SurfaceGroup,
        resolved: com.supernova.launcher.ui.theme.ResolvedSurface,
        surface: Int
    ): Int {
        if (group != SurfaceGroup.PANELS) return resolved.text
        val sample = SampleLabel.shows(PreviewKind.THEME, Backdrop.supported(), Backdrop.saved(context) != null)
        val darkText = LabelShadow.lightWallpaper(context).takeUnless { sample }
        return WallpaperLabels.onPanel(resolved.text, resolved.textPicked, darkText, surface)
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

    // vertical: where in the plate its name and dot sit.
    private fun sample(group: SurfaceGroup, radiusDp: Int, vertical: Int = Gravity.CENTER_VERTICAL): View {
        val label = TextView(context).apply {
            setText(EnumLabels.of(group))
            textSize = LABEL_SP
            maxLines = 1
        }
        val dot = GradientDrawable().apply { shape = GradientDrawable.OVAL }
        val plate = FrameLayout(context).apply {
            val pad = dp(PLATE_PAD_DP)
            setPadding(pad, pad / 2, pad, pad / 2)
            addView(label, FrameLayout.LayoutParams(WRAP, WRAP, vertical or Gravity.START))
            addView(
                View(context).apply { background = dot },
                FrameLayout.LayoutParams(dp(DOT_DP), dp(DOT_DP), vertical or Gravity.END)
            )
            onSample?.let { open ->
                contentDescription = context.getString(EnumLabels.of(group))
                setOnClickListener { open(group) }
            }
        }
        val sample = Sample(group, plate, label, dot)
        sample.shape.cornerRadius = dp(radiusDp).toFloat()
        sample.shape.stage = stage
        sample.shape.stageMap = BackdropDrawable.StageMap.CENTER
        plate.background = sample.shape
        samples += sample
        return plate
    }

    private fun dp(value: Int): Int = (value * density).toInt()

    private companion object {
        // Whether the samples show in the other mode than Settings': the
        // pill's, kept while the page is built again for each change.
        var flipped = false
        const val PAD_DP = 16
        const val GAP_DP = 12
        const val DOCK_HEIGHT_DP = 64
        const val PILL_END_DP = 4
        const val PILL_PLATE = 0x66000000
        const val PILL_MUTED = 0xB3FFFFFF.toInt()
        const val BOX_HEIGHT_DP = 248
        // As the cards' corners (SettingsGroupDecoration).
        const val BOX_RADIUS_DP = 20
        const val PLATE_PAD_DP = 16
        const val DOT_DP = 10
        const val BAR_HEIGHT_DP = 44
        const val MENU_HEIGHT_DP = 60
        const val MENU_WIDTH_DP = 210
        const val MENU_TOP_DP = 28
        const val MENU_RADIUS_DP = 16
        const val LABEL_SP = 14f
        const val ALPHA_MAX = 255
        const val ALPHA_SHIFT = 24
        const val RGB = 0x00FFFFFF
        const val MATCH = FrameLayout.LayoutParams.MATCH_PARENT
        const val WRAP = FrameLayout.LayoutParams.WRAP_CONTENT
    }
}
