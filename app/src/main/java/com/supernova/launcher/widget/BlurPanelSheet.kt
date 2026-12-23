package com.supernova.launcher.widget

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.settings.StyleStage
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.BackdropSettings
import com.supernova.launcher.ui.settings.color.ColorPickerPanel
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.TonalPalette
import kotlin.math.roundToInt

// Nebula: a Blur panel's settings, in the Style sheet's layout and colour:
// a sample of the panel on the wallpaper (StyleStage), Blur, Corners and
// the two margins, then its tint and the tint's opacity in the colour
// picker. Each change shows at once on the sample and on the panel behind
// the sheet, and is saved as it settles.
class BlurPanelSheet(
    private val context: Context,
    private val id: Int,
    private val palette: TonalPalette,
    private val prefs: LauncherPrefs
) : ColorPickerPanel.Listener {

    private val binding = SheetStylePickerBinding.inflate(LayoutInflater.from(context))
    private val dialog = Sheets.open(context)
    private var config = BlurPanels.of(context, id)
    private val picker = ColorPickerPanel(context, binding.colorPanel, palette, this).apply {
        offersGradient = true
        gradientLight = config.gradientLight
        gradientDirection = config.gradientPick()?.direction ?: config.gradientAngle
        isSelected = { it.gradient && config.gradient && it.gradientIndex == config.gradientIndex }
    }
    private val stage = StyleStage(context, binding)
    private val sample = stage.backdrop(BackdropDrawable(SurfaceId.HOME, clearToo = true)).also {
        // The panel's own gradient, as BlurPanelDrawable draws it.
        it.gradient = { config.gradientPick() }
    }
    // The rows go where the Style sheet has its contrast row: under the
    // sample, over the picker.
    private val column = binding.contrastRow.parent as ViewGroup
    private var rowAt = column.indexOfChild(binding.contrastRow)

    fun show(onDismiss: () -> Unit) {
        binding.styleTitle.setText(R.string.blur_panel_title)
        listOf(
            binding.slotGroup, binding.contrastRow, binding.styleDefault, binding.styleGlassNote,
            binding.stripText, binding.stripAccent, binding.styleRevert
        ).forEach { it.visibility = View.GONE }
        // The sample is a cell's height; the margins shrink the panel in it.
        binding.stripSurface.layoutParams = FrameLayout.LayoutParams(MATCH, MATCH)
        stage.view.layoutParams.height = context.dp(PREVIEW_DP)
        binding.stripSurface.background = sample
        renderSample()
        Backdrop.warm(context)
        // A panel's blur is in whole percents; the label reads tenths.
        val blurLabel = { value: Int ->
            BackdropSettings.label(context, BlurPanelConfig.strength(value))
        }
        slider(R.string.backdrop_style, BlurPanelConfig.BLUR_MAX, config.blur, blurLabel) {
            config.copy(blur = it)
        }
        slider(R.string.style_corner_radius, BlurPanelConfig.CORNER_MAX_DP, config.cornerDp, ::dpLabel) {
            config.copy(cornerDp = it)
        }
        slider(R.string.blur_panel_margin_x, BlurPanelConfig.MARGIN_MAX_DP, config.marginXDp, ::dpLabel) {
            config.copy(marginXDp = it)
        }
        slider(R.string.blur_panel_margin_y, BlurPanelConfig.MARGIN_MAX_DP, config.marginYDp, ::dpLabel) {
            config.copy(marginYDp = it)
        }
        val tint = HexColor.parse(config.color) ?: Color.TRANSPARENT
        picker.show(tint, (Color.alpha(tint) * PERCENT / OPAQUE.toFloat()).roundToInt())
        dialog.setContentView(binding.root)
        StyleStage.paintSheet(context, dialog, prefs)
        dialog.setOnDismissListener {
            picker.remember()
            BlurPanels.save(context, id, config)
            onDismiss()
        }
        dialog.show()
    }

    override fun onColor(spec: ColorSpec, live: Boolean) {
        val rgb = when {
            spec.gradient -> null
            spec.fixed != null -> HexColor.parse(spec.fixed)
            spec.role != null && spec.tone != null -> palette.tone(spec.role, spec.tone)
            else -> null
        }
        // A colour picked while there is none shows at full strength (a
        // gradient picked at 0% drew nothing).
        val alpha = Color.alpha(HexColor.parse(config.color) ?: 0).takeIf { it > 0 }
            ?: OPAQUE.also { picker.showOpacity(PERCENT) }
        when {
            spec.gradient -> change(
                config.copy(
                    color = HexColor.format((alpha shl ALPHA_SHIFT) or ((HexColor.parse(config.color) ?: 0) and RGB)),
                    gradient = true, gradientIndex = spec.gradientIndex, gradientLight = spec.gradientLight,
                    gradientFlip = false, gradientAngle = spec.gradientAngle
                ),
                live
            )
            rgb != null -> change(
                config.copy(color = HexColor.format((alpha shl ALPHA_SHIFT) or (rgb and RGB)), gradient = false), live
            )
        }
    }

    override fun onOpacity(percent: Int, live: Boolean) {
        val rgb = HexColor.parse(config.color) ?: 0
        val alpha = (percent * OPAQUE / PERCENT.toFloat()).roundToInt()
        change(config.copy(color = HexColor.format((alpha shl ALPHA_SHIFT) or (rgb and RGB))), live)
    }

    private fun change(next: BlurPanelConfig, live: Boolean) {
        config = next
        BlurPanels.save(context, id, next, persist = !live)
        renderSample()
    }

    // The sample as the panel draws: tint, corners and blur, inset by the
    // margins.
    private fun renderSample() {
        sample.setColor(HexColor.parse(config.color) ?: Color.TRANSPARENT)
        sample.cornerRadius = context.dp(config.cornerDp).toFloat()
        sample.strength = BlurPanelConfig.strength(config.blur)
        val params = binding.stripSurface.layoutParams as FrameLayout.LayoutParams
        params.setMargins(
            context.dp(config.marginXDp), context.dp(config.marginYDp),
            context.dp(config.marginXDp), context.dp(config.marginYDp)
        )
        binding.stripSurface.layoutParams = params
    }

    private fun dpLabel(value: Int) = context.getString(R.string.blur_panel_dp, value)

    // A label with its value over a bar between minus and plus, in the
    // colour pickers' look (PickerRows).
    private fun slider(
        @StringRes title: Int,
        max: Int,
        start: Int,
        label: (Int) -> String,
        apply: (Int) -> BlurPanelConfig
    ) {
        val range = com.supernova.launcher.ui.settings.color.PickerRows.Range(title, max, start)
        val row = com.supernova.launcher.ui.settings.color.PickerRows.seek(context, range, label) { v, live ->
            change(apply(v), live)
        }
        column.addView(
            row.view, rowAt++, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = context.dp(GAP_DP) }
        )
    }

    private companion object {
        const val PREVIEW_DP = 128
        const val GAP_DP = 12
        const val PERCENT = 100
        const val OPAQUE = 0xFF
        const val ALPHA_SHIFT = 24
        const val RGB = 0x00FFFFFF
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}
