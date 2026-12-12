package com.supernova.launcher.ui.settings

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.color.ColorPickerPanel
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.SurfaceShapes
import com.supernova.launcher.ui.theme.TonalPalette

// A color setting as its sheet opens: the title, the stored value
// ("" = Default), Default's color, and how the opacity moves.
class ColorPick(
    @StringRes val title: Int,
    val current: String,
    val defaultColor: Int,
    // The opacity moves in steps of this many percent: the slider snaps to
    // them and the minus and plus go one step.
    val opacityStep: Int = 1,
    // The opacity a color starts at when it's picked, until the slider moves.
    val pickOpacity: Int = 100,
    // The Default button's name: None where Default is no color at all.
    @StringRes val defaultLabel: Int = R.string.option_default
)

// One color and its opacity for a setting stored as an ARGB string
// ("" = Default), in the colour picker (ColorPickerPanel). Every change goes
// to onPick at once; the caller decides when it is saved. Nebula: it is
// opened over a live preview (a settings page's, the folder icon editor's),
// so it is a low sheet with no sample of its own and no dim, in the
// settings pages' colour.
class ColorSheet(
    private val context: Context,
    private val palette: TonalPalette,
    private val setting: ColorPick,
    private val prefs: LauncherPrefs
) : ColorPickerPanel.Listener {
    private val binding = SheetStylePickerBinding.inflate(LayoutInflater.from(context))
    private val defaultColor = setting.defaultColor
    private val opacityStep = setting.opacityStep
    private val defaultOpacity = percent(defaultColor)
    private val dialog = Sheets.open(context)

    // The picked color, opaque (null = Default), and the opacity in percent.
    private var rgb: Int? = null
    private var opacity = defaultOpacity

    // Picking a color shows it at pickOpacity (solid, as the fixed list did,
    // unless the setting says otherwise) until the opacity moves.
    private var opacityMoved = false
    private var onPick: (String) -> Unit = {}
    private val panel = ColorPickerPanel(context, binding.colorPanel, palette, this, opacityStep).apply {
        isSelected = { spec -> rgb != null && specColor(spec) == rgb }
    }

    init {
        // A shorter square, leaving room above the sheet for the preview.
        binding.colorPanel.findViewById<View>(R.id.colorPlane).layoutParams.height = context.dp(PLANE_DP)
    }

    fun show(onPick: (String) -> Unit) {
        // Nebula (E3): every write goes through here, so Revert shows once
        // the value is no longer the one the sheet opened on.
        this.onPick = { value ->
            onPick(value)
            binding.styleRevert.visibility = if (value != setting.current) View.VISIBLE else View.INVISIBLE
        }
        openOn(setting.current)
        binding.styleRevert.setOnClickListener {
            openOn(setting.current)
            // The stored text itself: a percent can't carry every alpha back.
            this.onPick(setting.current)
            renderStrip()
            panel.show(rgb ?: defaultColor, opacity)
        }
        binding.styleTitle.setText(setting.title)
        binding.styleDefault.setText(setting.defaultLabel)
        listOf(binding.slotGroup, binding.stripSurface, binding.contrastRow)
            .forEach { it.visibility = View.GONE }
        // Default is the whole default, its opacity included (#298, #349).
        binding.styleDefault.setOnClickListener {
            rgb = null
            opacity = defaultOpacity
            opacityMoved = false
            this.onPick(value())
            renderStrip()
            panel.show(defaultColor, opacity)
        }
        renderStrip()
        panel.show(rgb ?: defaultColor, opacity)
        dialog.setContentView(binding.root)
        StyleStage.paintSheet(context, dialog, prefs)
        Sheets.overPreview(dialog)
        dialog.setOnDismissListener { panel.remember() }
        dialog.show()
    }

    // The picked colour and its opacity as a stored value has them ("" is
    // Default).
    private fun openOn(value: String) {
        val stored = value.takeIf { it.isNotEmpty() }?.let(HexColor::parse)
        rgb = stored?.or(OPAQUE)
        opacity = stored?.let(::percent) ?: defaultOpacity
        opacityMoved = stored != null && opacity != setting.pickOpacity
    }

    override fun onColor(spec: ColorSpec, live: Boolean) {
        rgb = specColor(spec)
        if (!opacityMoved) {
            opacity = if (rgb == null) defaultOpacity else setting.pickOpacity
            panel.showOpacity(opacity)
        }
        onPick(value())
        renderStrip()
    }

    override fun onOpacity(percent: Int, live: Boolean) {
        opacity = percent
        opacityMoved = true
        // Opacity alone still makes a colour of the default one.
        if (rgb == null) rgb = defaultColor or OPAQUE
        renderStrip()
        if (!live) onPick(value())
    }

    override fun onDone() = dialog.dismiss()

    // Default at its own opacity is stored as "": a percent can't carry
    // every alpha back exactly.
    private fun isDefault() = rgb == null && opacity == defaultOpacity

    private fun color(): Int = if (isDefault()) {
        defaultColor
    } else {
        ((rgb ?: defaultColor) and OPAQUE.inv()) or (Math.round(opacity * MAX_ALPHA / FULL.toFloat()) shl ALPHA_SHIFT)
    }

    private fun value(): String = if (isDefault()) "" else HexColor.format(color())

    private fun specColor(spec: ColorSpec): Int? = when {
        spec.fixed != null -> HexColor.parse(spec.fixed)?.or(OPAQUE)
        spec.role != null && spec.tone != null -> palette.tone(spec.role, spec.tone) or OPAQUE
        else -> null
    }

    private fun renderStrip() {
        binding.stripSurface.background = SurfaceShapes.background(color(), null, context.dp(STRIP_RADIUS_DP).toFloat())
    }

    companion object {
        private const val OPAQUE = 0xFF000000.toInt()
        private const val FULL = 100
        private const val MAX_ALPHA = 255
        private const val ALPHA_SHIFT = 24
        private const val STRIP_RADIUS_DP = 14
        private const val PLANE_DP = 150

        fun percent(color: Int): Int = (color ushr ALPHA_SHIFT) * FULL / MAX_ALPHA
    }
}
