package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.color.ColorPickerPanel
import com.supernova.launcher.ui.settings.color.Presets
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.SurfaceShapes
import com.supernova.launcher.ui.theme.TonalPalette

// Nebula: one solid colour for a setting that has no opacity (the accent,
// the palette's own colour), in the colour picker (ColorPickerPanel) under
// a sample: the colour as text and as a dot on a raised surface. A colour
// is saved once it settles (a drag let go, a swatch, the sheet closing on a
// typed hex); presets, when given, go to onPreset by key.
class SolidColorSheet(
    private val context: Context,
    private val palette: TonalPalette,
    private val pick: SolidColorPick
) : ColorPickerPanel.Listener {

    private val binding = SheetStylePickerBinding.inflate(LayoutInflater.from(context))
    private val dialog = Sheets.open(context)
    private val dot = GradientDrawable().apply { shape = GradientDrawable.OVAL }
    private val panel = ColorPickerPanel(context, binding.colorPanel, palette, this, presets = pick.presets).also {
        it.opacityShown = false
    }
    private val presetColors = pick.presets?.items.orEmpty().associate { it.key to it.color }

    // A colour still being made (a drag, a hex being typed), saved if the
    // sheet closes on it.
    private var pending: Int? = null

    // onDismiss: after the last colour is saved.
    fun show(onDismiss: () -> Unit = {}) {
        val current = pick.current
        binding.styleTitle.setText(pick.title)
        listOf(binding.slotGroup, binding.contrastRow, binding.styleDefault).forEach { it.visibility = View.GONE }
        binding.stripSurface.background = SurfaceShapes.background(
            context.getColor(R.color.raised), null, context.dp(STRIP_RADIUS_DP).toFloat()
        )
        binding.stripAccent.background = dot
        renderStrip(current)
        panel.show(current or OPAQUE, FULL)
        dialog.setContentView(binding.root)
        dialog.setOnDismissListener {
            pending?.let(pick.onColor)
            panel.remember()
            onDismiss()
        }
        dialog.show()
    }

    override fun onColor(spec: ColorSpec, live: Boolean) {
        val rgb = colorOf(spec) ?: return
        renderStrip(rgb)
        if (live) {
            pending = rgb
        } else {
            pending = null
            pick.onColor(rgb)
        }
    }

    override fun onPreset(key: String) {
        pending = null
        presetColors[key]?.let(::renderStrip)
        pick.onPreset(key)
    }

    override fun onOpacity(percent: Int, live: Boolean) = Unit

    override fun onDone() = dialog.dismiss()

    private fun colorOf(spec: ColorSpec): Int? = when {
        spec.fixed != null -> HexColor.parse(spec.fixed)?.or(OPAQUE)
        spec.role != null && spec.tone != null -> palette.tone(spec.role, spec.tone) or OPAQUE
        else -> null
    }

    private fun renderStrip(color: Int) {
        binding.stripText.setTextColor(color or OPAQUE)
        dot.setColor(color or OPAQUE)
    }

    private companion object {
        const val OPAQUE = 0xFF000000.toInt()
        const val FULL = 100
        const val STRIP_RADIUS_DP = 14
    }
}

// What SettingsCatalogue.Actions.pickSolidColor shows: the title, the
// colour now, named presets (by key) and the writes.
class SolidColorPick(
    @StringRes val title: Int,
    val current: Int,
    val presets: Presets? = null,
    val onPreset: (String) -> Unit = {},
    val onColor: (Int) -> Unit
)
