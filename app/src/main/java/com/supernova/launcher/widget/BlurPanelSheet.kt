package com.supernova.launcher.widget

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.settings.StyleStage
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.Steppers
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.BackdropSettings
import com.supernova.launcher.ui.settings.color.ColorPickerPanel
import com.supernova.launcher.ui.textSizeOf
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
    private val picker = ColorPickerPanel(context, binding.colorPanel, palette, this)
    private val stage = StyleStage(context, binding)
    private val sample = stage.backdrop(BackdropDrawable(SurfaceId.HOME, clearToo = true))
    // The rows go where the Style sheet has its contrast row: under the
    // sample, over the picker.
    private val column = binding.contrastRow.parent as ViewGroup
    private var rowAt = column.indexOfChild(binding.contrastRow)

    fun show(onDismiss: () -> Unit) {
        binding.styleTitle.setText(R.string.blur_panel_title)
        listOf(
            binding.slotGroup, binding.contrastRow, binding.styleDefault, binding.styleGlassNote,
            binding.stripText, binding.stripAccent
        ).forEach { it.visibility = View.GONE }
        // The sample is a cell's height; the margins shrink the panel in it.
        binding.stripSurface.layoutParams = FrameLayout.LayoutParams(MATCH, MATCH)
        stage.view.layoutParams.height = context.dp(PREVIEW_DP)
        binding.stripSurface.background = sample
        renderSample()
        // A panel's blur is in whole percents; the label reads tenths.
        val blurLabel = { value: Int ->
            BackdropSettings.label(context, value * com.supernova.launcher.data.BlurTenths.PER_PERCENT)
        }
        slider(R.string.backdrop_style, BlurPanelConfig.BLUR_MAX, config.blur, blurLabel) {
            config.copy(blur = it)
        }
        slider(R.string.blur_panel_corners, BlurPanelConfig.CORNER_MAX_DP, config.cornerDp, ::dpLabel) {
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
            spec.fixed != null -> HexColor.parse(spec.fixed) ?: return
            spec.role != null && spec.tone != null -> palette.tone(spec.role, spec.tone)
            else -> return
        }
        val alpha = Color.alpha(HexColor.parse(config.color) ?: 0)
        change(config.copy(color = HexColor.format((alpha shl ALPHA_SHIFT) or (rgb and RGB))), live)
    }

    override fun onOpacity(percent: Int, live: Boolean) {
        val rgb = HexColor.parse(config.color) ?: 0
        val alpha = (percent * OPAQUE / PERCENT.toFloat()).roundToInt()
        change(config.copy(color = HexColor.format((alpha shl ALPHA_SHIFT) or (rgb and RGB))), live)
    }

    override fun onDone() = dialog.dismiss()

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
        sample.strength = config.blur * com.supernova.launcher.data.BlurTenths.PER_PERCENT
        val params = binding.stripSurface.layoutParams as FrameLayout.LayoutParams
        params.setMargins(
            context.dp(config.marginXDp), context.dp(config.marginYDp),
            context.dp(config.marginXDp), context.dp(config.marginYDp)
        )
        binding.stripSurface.layoutParams = params
    }

    private fun dpLabel(value: Int) = context.getString(R.string.blur_panel_dp, value)

    // A label with its value over a bar between minus and plus, as the
    // Style sheet's Blur.
    private fun slider(
        @StringRes title: Int,
        max: Int,
        start: Int,
        label: (Int) -> String,
        apply: (Int) -> BlurPanelConfig
    ) {
        val value = TextView(context).apply { secondary() }
        val heading = LinearLayout(context).apply {
            addView(TextView(context).apply { setText(title); secondary() })
            addView(value, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = context.dp(GAP_SM_DP) })
        }
        val seek = SeekBar(context).apply {
            this.max = max
            progress = start
            contentDescription = context.getString(title)
        }
        val move = { live: Boolean ->
            value.text = label(seek.progress)
            change(apply(seek.progress), live)
        }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) move(true)
            }

            override fun onStartTrackingTouch(bar: SeekBar) = Unit

            override fun onStopTrackingTouch(bar: SeekBar) = move(false)
        })
        val bar = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(stepper(seek, -1, R.drawable.ic_step_minus, R.string.stepper_decrease) { move(false) })
            addView(seek, LinearLayout.LayoutParams(0, WRAP, 1f))
            addView(stepper(seek, 1, R.drawable.ic_step_plus, R.string.stepper_increase) { move(false) })
        }
        value.text = label(start)
        column.addView(
            heading, rowAt++, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = context.dp(GAP_DP) }
        )
        column.addView(bar, rowAt++, LinearLayout.LayoutParams(MATCH, context.dp(STEPPER_DP)))
    }

    private fun stepper(seek: SeekBar, delta: Int, icon: Int, description: Int, step: () -> Unit) =
        ImageButton(context).apply {
            setBackgroundResource(R.drawable.bg_step_circle)
            setImageResource(icon)
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            val pad = context.dp(GAP_DP)
            setPadding(pad, pad, pad, pad)
            contentDescription = context.getString(description)
            layoutParams = LinearLayout.LayoutParams(context.dp(STEPPER_DP), context.dp(STEPPER_DP))
            Steppers.bar(this, seek, delta, onStep = step)
        }

    private fun TextView.secondary() {
        setTextColor(context.getColor(R.color.textSecondary))
        textSizeOf(R.dimen.text_secondary)
    }

    private companion object {
        const val PREVIEW_DP = 128
        const val GAP_DP = 12
        const val GAP_SM_DP = 8
        const val STEPPER_DP = 40
        const val PERCENT = 100
        const val OPAQUE = 0xFF
        const val ALPHA_SHIFT = 24
        const val RGB = 0x00FFFFFF
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}
