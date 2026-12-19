package com.supernova.launcher.ui

import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.ui.settings.BackdropSettings
import com.supernova.launcher.ui.settings.color.ColorPickerPanel
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.theme.GradientDirection
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.GradientPick
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.TonalPalette
import com.supernova.launcher.ui.theme.WallpaperGradient
import com.supernova.launcher.ui.theme.gradientPick
import com.supernova.launcher.widget.LookSource
import com.supernova.launcher.widget.BlurPanelConfig
import com.supernova.launcher.widget.BlurPanels
import com.supernova.launcher.widget.WidgetShadow
import com.supernova.launcher.widget.WidgetTheme
import kotlin.math.roundToInt

// Nebula: a widget's look in its Style screen (WidgetLooks; for a Blur panel,
// the panel itself): a colour and a blur, on the widget's background or on
// its content, a shadow under either (its colour and strength), its corners,
// and its padding (a panel: its margins); or the theme's colours in place of
// its own (Follow the theme). The colour rows edit whichever "Apply to"
// picks. Each change shows on the widget at once and is written on Save;
// Back puts back the look it had, or none.
// Two interfaces' worth of callbacks (the screen's and the picker's).
@Suppress("TooManyFunctions")
class LookSection(
    private val activity: AppCompatActivity,
    widget: LookWidget,
    private val palette: TonalPalette
) : StyleSection, ColorPickerPanel.Listener {

    // What the colour rows edit.
    private enum class Target { BACKGROUND, CONTENT, BACK_SHADOW, CONTENT_SHADOW }

    private val widgetId = widget.id
    private val panel = widget.panel
    private val clock = widget.clock
    private val plainCornerDp = widget.cornerDp

    private val hadLook = panel || BlurPanels.has(activity, widgetId)
    private val original = if (hadLook) BlurPanels.of(activity, widgetId) else BlurPanelConfig.plain(plainCornerDp)
    private var look = original
    private var target = Target.BACKGROUND
    private var changed = false

    init {
        // Every blur made ahead, for the Blur bar to walk without waiting.
        Backdrop.warm(activity)
    }
    private lateinit var picker: ColorPickerPanel
    private lateinit var pickerRow: View
    private lateinit var setBlur: (Int) -> Unit
    private lateinit var blurRow: View
    private lateinit var setStrength: (Int) -> Unit
    private lateinit var strengthRow: View

    override val title: CharSequence =
        activity.getString(if (panel) R.string.blur_panel_title else R.string.widget_look)

    override fun addRows(rows: DialogRows) {
        rows.addChoice(R.string.widget_look_colors_from, SOURCES, look.source) {
            change(look.from(it))
            showTarget()
        }
        if (!panel) {
            rows.addChoice(R.string.widget_look_target, targets(), target) {
                target = it
                showTarget()
            }
        }
        val holder = FrameLayout(activity)
        rows.addView(holder)
        pickerRow = holder
        picker = ColorPickerPanel(activity, holder, palette, this)
        picker.isSelected = { spec -> spec.gradient && targetPick()?.index == spec.gradientIndex }
        setBlur = rows.addSlider(
            SliderSpec(R.string.widget_look_blur, 0..BlurPanelConfig.BLUR_MAX, 1) {
                BackdropSettings.label(activity, BlurPanelConfig.strength(it))
            },
            look.blur
        ) { change(if (target == Target.CONTENT) look.copy(contentBlur = it) else look.copy(blur = it)) }
        blurRow = lastRow(rows)
        setStrength = rows.addSlider(
            SliderSpec(R.string.label_shadow_strength, 0..WidgetShadow.MAX, 1) {
                activity.getString(R.string.opacity_percent, it)
            },
            0
        ) { strength -> change(withShadow(targetShadow().copy(strength = strength))) }
        strengthRow = lastRow(rows)
        addShapeRows(rows)
        showTarget()
    }

    // Background and content, and their shadows; the content's only where it
    // is drawn: a Clock's text, anything else's from Android 12.
    private fun targets(): List<Pair<Target, Int>> = listOfNotNull(
        Target.BACKGROUND to R.string.widget_look_background,
        Target.CONTENT to R.string.widget_look_content,
        Target.BACK_SHADOW to R.string.widget_look_back_shadow,
        (Target.CONTENT_SHADOW to R.string.widget_look_content_shadow)
            .takeIf { clock || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
    )

    private fun lastRow(rows: DialogRows): View = rows.column.getChildAt(rows.column.childCount - 1)

    private fun addShapeRows(rows: DialogRows) {
        rows.addSlider(dpSpec(R.string.blur_panel_corners, BlurPanelConfig.CORNER_MAX_DP), look.cornerDp) {
            change(look.copy(cornerDp = it))
        }
        if (panel) {
            rows.addSlider(dpSpec(R.string.blur_panel_margin_x, BlurPanelConfig.MARGIN_MAX_DP), look.marginXDp) {
                change(look.copy(marginXDp = it))
            }
            rows.addSlider(dpSpec(R.string.blur_panel_margin_y, BlurPanelConfig.MARGIN_MAX_DP), look.marginYDp) {
                change(look.copy(marginYDp = it))
            }
        } else {
            rows.addSlider(dpSpec(R.string.padding, BlurPanelConfig.PADDING_MAX_DP), look.paddingDp) {
                change(look.copy(paddingDp = it))
            }
        }
    }

    private fun dpSpec(title: Int, max: Int) =
        SliderSpec(title, 0..max, 1) { activity.getString(R.string.blur_panel_dp, it) }

    private val onShadow: Boolean get() = target == Target.BACK_SHADOW || target == Target.CONTENT_SHADOW

    // The picker and the bars show the picked target's. The wallpaper
    // gradients are the background's, and a Clock's text's. A colour the
    // theme gives (Follow the theme) has no picker.
    private fun showTarget() {
        val given = target == Target.BACKGROUND || (target == Target.CONTENT && clock)
        val themed = look.source != LookSource.OWN && given
        pickerRow.isVisible = !themed
        blurRow.isVisible = !onShadow
        strengthRow.isVisible = onShadow
        picker.offersGradient = target == Target.BACKGROUND || (target == Target.CONTENT && clock)
        // A Clock's text has its opacity in the Clock section, once.
        picker.opacityShown = !(target == Target.CONTENT && clock)
        val pick = targetPick()
        picker.gradientLight = pick?.light ?: WallpaperGradient.LIGHT_DEFAULT
        picker.gradientDirection = pick?.direction ?: GradientDirection.DEFAULT
        val color = targetColor()
        // A gradient shows as its first colour, not as the solid under it.
        val shown = pick?.let { WallpaperGradient.ends(activity, it)[0] } ?: color
        picker.show(shown, (Color.alpha(color) * PERCENT / OPAQUE.toFloat()).roundToInt())
        setBlur(if (target == Target.CONTENT) look.contentBlur else look.blur)
        if (onShadow) setStrength(targetShadow().strength)
    }

    // The target's colour. A Clock's text with none set starts from its own,
    // so an opacity moved first fades it, not turns it black.
    private fun targetColor(): Int = when (target) {
        Target.BACKGROUND -> HexColor.parse(look.color)
        Target.CONTENT -> look.contentColor?.let(HexColor::parse) ?: ownText()
        Target.BACK_SHADOW, Target.CONTENT_SHADOW -> targetShadow().argb()
    } ?: Color.TRANSPARENT

    private fun ownText(): Int? = if (clock) WidgetTheme.onWallpaper(activity).main else null

    private fun targetShadow(): WidgetShadow =
        if (target == Target.BACK_SHADOW) look.backShadow else look.contentShadow

    private fun withShadow(shadow: WidgetShadow): BlurPanelConfig =
        if (target == Target.BACK_SHADOW) look.copy(backShadow = shadow) else look.copy(contentShadow = shadow)

    private fun targetPick(): GradientPick? = when (target) {
        Target.BACKGROUND -> look.gradientPick()
        Target.CONTENT -> look.contentGradient
        else -> null
    }

    // The target as argb, a wallpaper gradient over it or not.
    private fun withTarget(argb: Int, pick: GradientPick?): BlurPanelConfig {
        val hex = HexColor.format(argb)
        return when (target) {
            Target.CONTENT -> look.copy(contentColor = hex, contentGradient = pick)
            Target.BACK_SHADOW, Target.CONTENT_SHADOW -> withShadow(targetShadow().copy(color = hex))
            Target.BACKGROUND -> look.copy(
                color = hex, gradient = pick != null, gradientIndex = pick?.index ?: look.gradientIndex,
                gradientLight = pick?.light ?: look.gradientLight,
                gradientFlip = if (pick != null) false else look.gradientFlip,
                gradientAngle = pick?.direction ?: look.gradientAngle
            )
        }
    }

    override fun onColor(spec: ColorSpec, live: Boolean) {
        val pick = spec.gradientPick()
        val rgb = when {
            pick != null -> targetColor()
            spec.fixed != null -> HexColor.parse(spec.fixed)
            spec.role != null && spec.tone != null -> palette.tone(spec.role, spec.tone)
            else -> null
        } ?: return
        // A colour picked while there is none shows at full strength.
        val alpha = Color.alpha(targetColor()).takeIf { it > 0 } ?: OPAQUE.also { picker.showOpacity(PERCENT) }
        change(withTarget(withAlpha(alpha, rgb), pick))
    }

    private fun withAlpha(alpha: Int, rgb: Int) = (alpha shl ALPHA_SHIFT) or (rgb and RGB)

    override fun onOpacity(percent: Int, live: Boolean) {
        change(withTarget(withAlpha((percent * OPAQUE / PERCENT.toFloat()).roundToInt(), targetColor()), targetPick()))
    }

    // Shown on the widget now (a drag or not); written on Save.
    private fun change(next: BlurPanelConfig) {
        look = next
        changed = true
        BlurPanels.save(activity, widgetId, next, persist = false)
    }

    override fun save() {
        picker.remember()
        if (changed) BlurPanels.save(activity, widgetId, look)
    }

    // A widget goes back to having no look; a panel to the panel's default.
    override fun reset() = restore(if (panel) BlurPanelConfig() else null)

    override fun cancel() {
        if (changed) restore(original.takeIf { hadLook })
    }

    private fun restore(to: BlurPanelConfig?) {
        if (to != null) BlurPanels.save(activity, widgetId, to) else BlurPanels.remove(activity, intArrayOf(widgetId))
    }

    private companion object {
        // Colors from: the look's own, the theme's Widgets look, or
        // Material's tones of the system's or the wallpaper's colours.
        val SOURCES = listOf(
            LookSource.OWN to R.string.widget_look_own_color,
            LookSource.THEME to R.string.widget_look_theme,
            LookSource.SYSTEM to R.string.palette_system,
            LookSource.WALLPAPER to R.string.palette_wallpaper
        )
        const val PERCENT = 100
        const val OPAQUE = 0xFF
        const val ALPHA_SHIFT = 24
        const val RGB = 0x00FFFFFF
    }
}

// Nebula: the widget a LookSection dresses: its id; whether it is a Blur
// panel (the look is the panel) or a Clock (its content's colour is its
// text's, a wallpaper gradient too); and the corners a new look starts with,
// every widget's.
class LookWidget(val id: Int, val panel: Boolean, val clock: Boolean, val cornerDp: Int)
