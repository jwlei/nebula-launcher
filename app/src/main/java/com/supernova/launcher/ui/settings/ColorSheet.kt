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
) {
    // Nebula (G4): a blur that goes with the colour (the Feed's background),
    // under the opacity: where it starts, in tenths, why it doesn't show for
    // now (BlurSupport.note), and its write.
    class Blur(val start: Int, @StringRes val note: Int? = null, val save: (Int) -> Unit)

    var blur: Blur? = null

    // Nebula: Copy from, for a setting that offers colours to copy (a
    // folder's border, BorderCopy): opens them, and gives the one picked.
    fun interface CopyFrom {
        fun open(put: (String) -> Unit)
    }

    var copyFrom: CopyFrom? = null
}

// One color and its opacity for a setting stored as an ARGB string
// ("" = Default), in the colour picker (ColorPickerPanel). A pick that is
// done goes to onPick at once. Nebula: one still under the finger, or a hex
// being typed, goes every so often (SAVE_DELAY_MS), which the page's preview
// follows, and as it ends: each is a write to the settings. The same
// full page as a surface's colours (StylePickerSheet), its page's preview at
// the top; for a page without one, the colour on the wallpaper.
class ColorSheet(
    private val context: Context,
    private val palette: TonalPalette,
    private val setting: ColorPick,
    private val prefs: LauncherPrefs,
    private val preview: PagePreview?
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
    private val saving = PendingSave({ binding.root.postDelayed(it, SAVE_DELAY_MS) }) { onPick(picked) }
    // Nebula: the value last picked and the blur as saved, for Revert.
    private var picked = setting.current
    private var blurNow = setting.blur?.start
    private var blurRow: com.supernova.launcher.ui.settings.color.PickerRows.Seek? = null
    private val panel = ColorPickerPanel(context, binding.colorPanel, palette, this, opacityStep).apply {
        isSelected = { spec -> rgb != null && specColor(spec) == rgb }
    }

    fun show(onPick: (String) -> Unit) {
        this.onPick = { value ->
            onPick(value)
            preview?.picked(value)
        }
        openOn(setting.current)
        binding.styleRevert.setOnClickListener {
            // Nebula: the blur the sheet opened on too.
            setting.blur?.takeIf { it.start != blurNow }?.let { blur ->
                blur.save(blur.start)
                blurNow = blur.start
                blurRow?.show(BackdropSettings.percent(blur.start))
            }
            openOn(setting.current)
            // The stored text itself: a percent can't carry every alpha back.
            put(setting.current, false)
            renderStrip()
            panel.show(rgb ?: defaultColor, opacity)
        }
        TitleFit.watch(binding.styleTitle)
        binding.styleTitle.setText(setting.title)
        binding.styleDefault.setText(setting.defaultLabel)
        listOf(binding.slotGroup, binding.stripText, binding.stripAccent, binding.contrastRow)
            .forEach { it.visibility = View.GONE }
        if (preview == null) StyleStage(context, binding)
        // Default is the whole default, its opacity included (#298, #349).
        binding.styleDefault.setOnClickListener {
            rgb = null
            opacity = defaultOpacity
            opacityMoved = false
            put(value(), false)
            renderStrip()
            panel.show(defaultColor, opacity)
        }
        renderStrip()
        panel.show(rgb ?: defaultColor, opacity)
        blurRow = setting.blur?.let { blur ->
            addBlurRow(context, binding, blur) { strength ->
                blur.save(strength)
                blurNow = strength
                showRevert()
            }
        }
        copyFrom(binding, setting.copyFrom) { value ->
            openOn(value)
            put(value, false)
            renderStrip()
            panel.show(rgb ?: defaultColor, opacity)
        }
        dialog.setContentView(binding.root)
        StyleStage.paintSheet(context, dialog, prefs)
        preview?.open(binding.stripSurface, dialog, setting.current)
        dialog.setOnDismissListener {
            saving.close()
            panel.remember()
        }
        dialog.show()
    }

    // Nebula (E3): every pick goes through here, for showRevert. live: more of
    // it is still to come, so its save waits, though not for the drag to rest.
    private fun put(value: String, live: Boolean) {
        picked = value
        showRevert()
        if (!live) saving.now() else if (!saving.isPending) saving.later()
    }

    // Nebula (E3): Revert shows once the colour or the blur is no longer the
    // one the sheet opened on.
    private fun showRevert() {
        val moved = picked != setting.current || blurNow != setting.blur?.start
        binding.styleRevert.visibility = if (moved) View.VISIBLE else View.INVISIBLE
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
        put(value(), live)
        renderStrip()
    }

    override fun onOpacity(percent: Int, live: Boolean) {
        opacity = percent
        opacityMoved = true
        // Opacity alone still makes a colour of the default one.
        if (rgb == null) rgb = defaultColor or OPAQUE
        renderStrip()
        put(value(), live)
    }

    // Default at its own opacity is stored as "": a percent can't carry
    // every alpha back exactly.
    private val isDefault: Boolean get() = rgb == null && opacity == defaultOpacity

    private fun color(): Int = if (isDefault) {
        defaultColor
    } else {
        ((rgb ?: defaultColor) and OPAQUE.inv()) or (alpha(opacity) shl ALPHA_SHIFT)
    }

    private fun value(): String = if (isDefault) "" else HexColor.format(color())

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
        private const val SAVE_DELAY_MS = 150L

        // Nebula: rounded, as color() rounds back, so 0xFE reads 100 and a
        // percent comes back as itself instead of dropping on each pick.
        fun percent(color: Int): Int = Math.round((color ushr ALPHA_SHIFT) * FULL / MAX_ALPHA.toFloat())

        // The alpha a percent stands for, rounded the same way.
        fun alpha(percent: Int): Int = Math.round(percent * MAX_ALPHA / FULL.toFloat())
    }
}

// Nebula (G4): the blur's bar under the opacity's, saved as a drag ends.
private fun addBlurRow(
    context: Context,
    binding: SheetStylePickerBinding,
    blur: ColorPick.Blur,
    saved: (Int) -> Unit
): com.supernova.launcher.ui.settings.color.PickerRows.Seek? {
    val anchor = binding.colorPanel.findViewById<View>(R.id.colorOpacityLine) ?: return null
    val range = com.supernova.launcher.ui.settings.color.PickerRows.Range(
        R.string.backdrop_style, BackdropSettings.FULL_PERCENT, BackdropSettings.percent(blur.start)
    )
    val row = com.supernova.launcher.ui.settings.color.PickerRows.seek(
        context, range, label = { BackdropSettings.label(context, BackdropSettings.strength(it)) }
    ) { percent, live -> if (!live) saved(BackdropSettings.strength(percent)) }
    row.note(blur.note)
    val parent = anchor.parent as android.view.ViewGroup
    parent.addView(row.view, parent.indexOfChild(anchor) + 1)
    return row
}

// Nebula: the panel's Copy from button, for a setting that offers colours to
// copy; put shows the one picked on the sheet and writes it.
private fun copyFrom(binding: SheetStylePickerBinding, copy: ColorPick.CopyFrom?, put: (String) -> Unit) {
    copy ?: return
    val button = binding.colorPanel.findViewById<View>(R.id.colorCopyFrom)
    button.visibility = View.VISIBLE
    button.setOnClickListener { copy.open(put) }
}
