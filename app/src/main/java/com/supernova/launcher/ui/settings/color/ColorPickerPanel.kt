package com.supernova.launcher.ui.settings.color

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ViewColorPickerBinding
import com.supernova.launcher.ui.StepperSpeech
import com.supernova.launcher.ui.TouchRoom
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.gradientPick
import com.supernova.launcher.ui.theme.WallpaperGradient
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.TonalPalette
import kotlin.math.roundToInt

// Nebula: any colour and its opacity, for the Style sheet and the colour
// sheet. It opens on the swatches (PaletteSwatches); the palette in its
// header opens the picker in their place: a square for saturation and
// brightness, the Hue bar, and the colour's hex to type, copy or paste.
// The Opacity bar is under both. It holds the colour being made and reports
// each change to the sheet, which saves it and shows it on its sample.
class ColorPickerPanel(
    private val context: Context,
    container: ViewGroup,
    palette: TonalPalette,
    private val listener: Listener,
    // The opacity moves in steps of this many percent.
    private val opacityStep: Int = 1,
    // Named choices of the setting's own, first on the Palette tab.
    presets: Presets? = null
) {
    interface Listener {
        // A colour picked: a palette tone or a fixed colour, solid. live: a
        // drag or typing still going on, so a save can wait.
        fun onColor(spec: ColorSpec, live: Boolean)

        // The opacity, in percent, as the Opacity bar or a hex sets it.
        fun onOpacity(percent: Int, live: Boolean)

        // One of the presets, by its key.
        fun onPreset(key: String) = Unit
    }

    private val binding = ViewColorPickerBinding.inflate(LayoutInflater.from(context), container, true)
    private val swatches = PaletteSwatches(
        context, binding.colorPalettePage, palette, presets,
        onPick = { spec, color -> pick(color) { listener.onColor(spec, live = false) } },
        onPreset = { preset -> pick(preset.color) { listener.onPreset(preset.key) } }
    )
    private val sample = Checker.Swatch(context, context.dp(SAMPLE_RADIUS_DP).toFloat())

    // Hue 0-360, saturation and brightness 0-1: kept here, so the square
    // and the bars never jump as the colour rounds through RGB.
    private val hsv = FloatArray(HSV_SIZE)
    private var opacity = FULL
    private var opened = false
    private val hexRow = HexRow(context, binding, ::fromHex)

    // The last colour made in the picker, for Recent once the sheet closes.
    private var made: Int? = null

    // Whether this colour has an opacity to set here (a surface's colour,
    // not its text); without one, the bar goes and the hex is six digits.
    var opacityShown = true
        set(value) {
            field = value
            binding.colorOpacityLine.isVisible = value
            render()
        }


    // Nebula: the picked gradient's brightness, its bar's start (set before
    // show). A move is a colour picked: the gradient at that brightness,
    // the swatches drawn again at it once the bar is let go.
    var gradientLight: Int
        get() = swatches.gradientLight
        set(value) {
            swatches.gradientLight = value
        }

    // And the way it runs (WallpaperGradient.DIRECTIONS).
    var gradientDirection: Int
        get() = swatches.gradientDirection
        set(value) {
            swatches.gradientDirection = value
        }

    // Nebula: the wallpaper gradients among the swatches (a surface's fill).
    // Set before show, or the swatches are drawn again.
    var offersGradient: Boolean
        get() = swatches.offersGradient
        set(value) {
            if (swatches.offersGradient == value) return
            swatches.offersGradient = value
            if (opened) swatches.render(RecentColors.read(context))
        }

    // Which swatch shows as picked.
    var isSelected: (ColorSpec) -> Boolean
        get() = swatches.isSelected
        set(value) {
            swatches.isSelected = value
        }

    private val rgb: Int get() = Color.HSVToColor(hsv)

    init {
        swatches.onGradientChange = { spec, live ->
            val first = WallpaperGradient.ends(context, requireNotNull(spec.gradientPick()))[0]
            if (live) listener.onColor(spec, live = true) else pick(first) { listener.onColor(spec, live = false) }
        }
        binding.colorSample.background = sample
        binding.colorCustom.setOnClickListener { showTab(palette = binding.colorPickerPage.isVisible) }
        binding.colorPlane.onChange = { saturation, brightness, done ->
            hsv[1] = saturation
            hsv[2] = brightness
            made(done)
        }
        binding.colorHue.kind = ColorBarView.Kind.HUE
        // Nebula: ten degrees a swipe; one took 36 swipes to cross a colour.
        binding.colorHue.step = HUE_STEP / FULL_HUE
        // The degrees, and the colour they are: "120°, Green".
        binding.colorHue.describe = {
            val hue = Color.HSVToColor(floatArrayOf(it * FULL_HUE, 1f, 1f))
            binding.root.context.getString(
                R.string.a11y_named, "${(it * FULL_HUE).roundToInt()}°", ColorNames.name(binding.root.context, hue)
            )
        }
        binding.colorHue.onChange = { fraction, done ->
            hsv[0] = fraction * FULL_HUE
            // A grey has no hue to show: moving Hue gives it some.
            if (hsv[1] < GREY) hsv[1] = PICKED_SATURATION
            if (hsv[2] < GREY) hsv[2] = PICKED_BRIGHTNESS
            made(done)
        }
        binding.colorOpacity.kind = ColorBarView.Kind.OPACITY
        binding.colorOpacity.step = opacityStep / FULL.toFloat()
        binding.colorOpacity.onChange = { fraction, done -> opacityMoved(fraction, done) }
        // A step at a time, held to run on; the write waits for the release.
        val settle = { listener.onOpacity(opacity, live = false) }
        val step = { delta: Int ->
            val target = (opacity + delta).coerceIn(0, FULL)
            (target != opacity).also { moves ->
                if (moves) {
                    opacity = target
                    hexRow.stopTyping()
                    render()
                    listener.onOpacity(opacity, live = true)
                }
            }
        }
        com.supernova.launcher.ui.Steppers.hold(binding.colorOpacityDown, { step(-opacityStep) }, settle)
        com.supernova.launcher.ui.Steppers.hold(binding.colorOpacityUp, { step(opacityStep) }, settle)
        StepperSpeech.name(binding.colorOpacityDown, binding.colorOpacityUp, R.string.style_opacity)
        // The small buttons take a touch just beside them too, up to the
        // bars and the hex field, which keep their own.
        TouchRoom.attach(
            binding.root,
            others = {
                listOf(
                    binding.colorOpacity, binding.colorHex, binding.colorPlane, binding.colorHue,
                    binding.colorPalettePage
                )
            }
        ) {
            listOf(
                binding.colorCopyFrom, binding.colorCustom, binding.colorOpacityDown, binding.colorOpacityUp,
                binding.colorCopy, binding.colorPaste
            )
        }
    }

    // Shows a colour from elsewhere (the setting's own, Default, a slot):
    // argb's colour, and opacity in percent. It opens on the swatches;
    // the picker is the palette button away.
    fun show(argb: Int, opacityPercent: Int) {
        Color.colorToHSV(argb, hsv)
        opacity = opacityPercent
        render()
        val recent = RecentColors.read(context)
        swatches.render(recent)
        if (!opened) {
            opened = true
            showTab(palette = true)
        }
    }

    // The opacity moved by the sheet itself (a colour picked solid).
    fun showOpacity(percent: Int) {
        opacity = percent
        render()
    }

    // The sheet is closing: the last colour made in the picker joins Recent.
    fun remember() {
        made?.let { RecentColors.add(context, it) }
    }

    // The swatches, or the picker in their place; the button reads as on
    // while the picker shows, and says where a tap goes.
    private fun showTab(palette: Boolean) {
        binding.colorPickerPage.isVisible = !palette
        binding.colorPalettePage.isVisible = palette
        binding.colorCustom.isActivated = !palette
        binding.colorCustom.alpha = if (palette) BUTTON_IDLE_ALPHA else 1f
        val leadsTo = context.getString(if (palette) R.string.color_tab_picker else R.string.color_tab_palette)
        binding.colorCustom.contentDescription = leadsTo
        binding.colorCustom.tooltipText = leadsTo
    }

    // A swatch: given as it is (a tone keeps its place in the palette),
    // and its colour shown in the picker.
    private fun pick(color: Int, report: () -> Unit) {
        Color.colorToHSV(color, hsv)
        report()
        render()
        swatches.render(RecentColors.read(context))
    }

    private fun made(done: Boolean) {
        hexRow.stopTyping()
        made = rgb
        render()
        listener.onColor(ColorSpec(fixed = HexColor.format(rgb)), live = !done)
    }

    private fun opacityMoved(fraction: Float, done: Boolean) {
        opacity = ((fraction * FULL / opacityStep).roundToInt() * opacityStep).coerceIn(0, FULL)
        hexRow.stopTyping()
        render()
        listener.onOpacity(opacity, live = !done)
    }

    private fun render() {
        val argb = (alphaOf(opacity) shl ALPHA_SHIFT) or (rgb and RGB)
        binding.colorPlane.hue = hsv[0]
        binding.colorPlane.show(hsv[1], hsv[2])
        ViewCompat.setStateDescription(
            binding.colorPlane,
            context.getString(R.string.color_plane_state, percentOf(hsv[1]), percentOf(hsv[2]))
        )
        binding.colorHue.show(hsv[0] / FULL_HUE)
        binding.colorOpacity.color = rgb
        binding.colorOpacity.show(opacity / FULL.toFloat())
        binding.colorOpacityValue.text = context.getString(R.string.opacity_percent, opacity)
        StepperSpeech.state(binding.colorOpacityDown, binding.colorOpacityUp, binding.colorOpacityValue.text)
        sample.color = if (opacityShown) argb else rgb
        hexRow.show(hex())
        binding.colorHeaderHex.text = hex()
    }

    private fun hex(): String =
        if (opacityShown) HexColor.format((alphaOf(opacity) shl ALPHA_SHIFT) or (rgb and RGB))
        else HexColor.format(rgb, withAlpha = false)

    // A whole colour, typed or pasted: its opacity too, when it has one.
    private fun fromHex(text: String, live: Boolean): Boolean {
        val color = HexColor.parse(text) ?: return false
        Color.colorToHSV(color, hsv)
        made = rgb
        if (opacityShown && HexColor.hasAlpha(text)) {
            opacity = ((color ushr ALPHA_SHIFT) * FULL / ALPHA_MAX.toFloat()).roundToInt()
            listener.onOpacity(opacity, live)
        }
        render()
        listener.onColor(ColorSpec(fixed = HexColor.format(rgb)), live)
        return true
    }

    private companion object {
        const val HSV_SIZE = 3
        const val FULL = 100
        const val FULL_HUE = 360f
        const val HUE_STEP = 10f
        const val ALPHA_MAX = 255
        const val ALPHA_SHIFT = 24
        const val RGB = 0x00FFFFFF
        const val GREY = 0.08f
        const val PICKED_SATURATION = 0.7f
        const val PICKED_BRIGHTNESS = 0.8f
        const val SAMPLE_RADIUS_DP = 12
        const val BUTTON_IDLE_ALPHA = 0.7f
    }
}

private const val PERCENT = 100
private const val MAX_ALPHA = 255

private fun alphaOf(percent: Int): Int = (percent * MAX_ALPHA / PERCENT.toFloat()).roundToInt()

private fun percentOf(fraction: Float): Int = (fraction * PERCENT).roundToInt()
