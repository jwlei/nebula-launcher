package com.supernova.launcher.ui

import android.graphics.Color
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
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
import com.supernova.launcher.widget.BlurPanelConfig
import com.supernova.launcher.widget.BlurPanels
import kotlin.math.roundToInt

// Nebula: a widget's look in its Style screen (WidgetLooks; for a Blur panel,
// the panel itself): a colour and a blur, on the widget's background or on
// its content, its corners, and its padding (a panel: its margins). The
// colour and blur rows edit whichever the "Apply to" chips pick. Each change
// shows on the widget at once and is written on Save; Back puts back the
// look it had, or none.
// Two interfaces' worth of callbacks (the screen's and the picker's).
@Suppress("TooManyFunctions")
class LookSection(
    private val activity: AppCompatActivity,
    widget: LookWidget,
    private val palette: TonalPalette,
    // The picker's Done: Save, and close.
    private val onDone: () -> Unit
) : StyleSection, ColorPickerPanel.Listener {

    private val widgetId = widget.id
    private val panel = widget.panel
    private val textGradients = widget.clock
    private val plainCornerDp = widget.cornerDp

    private val hadLook = panel || BlurPanels.has(activity, widgetId)
    private val original = if (hadLook) BlurPanels.of(activity, widgetId) else BlurPanelConfig.plain(plainCornerDp)
    private var look = original
    private var onContent = false
    private var changed = false

    init {
        // Every blur made ahead, for the Blur bar to walk without waiting.
        Backdrop.warm(activity)
    }
    private lateinit var picker: ColorPickerPanel
    private lateinit var setBlur: (Int) -> Unit

    override val title: CharSequence =
        activity.getString(if (panel) R.string.blur_panel_title else R.string.widget_look)

    override fun addRows(rows: DialogRows) {
        if (!panel) {
            rows.addChoice(
                R.string.widget_look_target,
                listOf(false to R.string.widget_look_background, true to R.string.widget_look_content),
                onContent
            ) {
                onContent = it
                showTarget()
            }
        }
        val holder = FrameLayout(activity)
        rows.addView(holder)
        picker = ColorPickerPanel(activity, holder, palette, this)
        picker.isSelected = { spec -> spec.gradient && targetPick()?.index == spec.gradientIndex }
        setBlur = rows.addSlider(
            SliderSpec(R.string.widget_look_blur, 0..BlurPanelConfig.BLUR_MAX, 1) {
                BackdropSettings.label(activity, BlurPanelConfig.strength(it))
            },
            look.blur
        ) { change(if (onContent) look.copy(contentBlur = it) else look.copy(blur = it)) }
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
        showTarget()
    }

    private fun dpSpec(title: Int, max: Int) =
        SliderSpec(title, 0..max, 1) { activity.getString(R.string.blur_panel_dp, it) }

    // The picker and the blur row show the picked target's. The wallpaper
    // gradients are the background's, and a Clock's text's.
    private fun showTarget() {
        picker.offersGradient = !onContent || textGradients
        val pick = targetPick()
        picker.gradientLight = pick?.light ?: WallpaperGradient.LIGHT_DEFAULT
        picker.gradientDirection = pick?.direction ?: GradientDirection.DEFAULT
        val color = targetColor()
        picker.show(color, (Color.alpha(color) * PERCENT / OPAQUE.toFloat()).roundToInt())
        setBlur(if (onContent) look.contentBlur else look.blur)
    }

    private fun targetColor(): Int =
        HexColor.parse(if (onContent) look.contentColor.orEmpty() else look.color) ?: Color.TRANSPARENT

    private fun targetPick(): GradientPick? = if (onContent) look.contentGradient else look.gradientPick()

    // The target as argb, a wallpaper gradient over it or not.
    private fun withTarget(argb: Int, pick: GradientPick?): BlurPanelConfig {
        val hex = HexColor.format(argb)
        if (onContent) return look.copy(contentColor = hex, contentGradient = pick)
        return look.copy(
            color = hex, gradient = pick != null, gradientIndex = pick?.index ?: look.gradientIndex,
            gradientLight = pick?.light ?: look.gradientLight,
            gradientFlip = if (pick != null) false else look.gradientFlip,
            gradientAngle = pick?.direction ?: look.gradientAngle
        )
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

    override fun onDone() = onDone.invoke()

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
