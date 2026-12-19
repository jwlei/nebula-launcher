package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.ViewCompat
import com.supernova.launcher.R
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PaneGlass
import com.supernova.launcher.data.Pref
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.WindowBlur
import com.supernova.launcher.ui.theme.PaletteFactory
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula (G3): in the colour sheet of the home and drawer search bars and
// the folder window, their background: Solid (the colour, with the sheet's
// opacity and blur) or Glass, with its Frost and Tint, and for the folder
// window the Glass blur. What it stores is where it always was: the bars'
// configs (DesktopSearchBarConfig.glassStored) and GlassPrefs for folders.
internal class SheetGlass private constructor(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val surface: SurfaceId,
    private val binding: SheetStylePickerBinding,
    // Glass on or off, for the sheet's opacity and blur.
    private val onGlass: (Boolean) -> Unit
) {
    private fun prefs(): LauncherPrefs = viewModel.state.value.prefs

    private fun stored(prefs: LauncherPrefs = prefs()): PaneGlass.Stored = when (surface) {
        SurfaceId.SEARCH_BAR -> SearchBarPrefs.desktopBar(prefs).glassStored
        SurfaceId.DRAWER_SEARCH_BAR -> SearchBarPrefs.drawerBar(prefs).glassStored
        else -> GlassPrefs.folderStored(prefs)
    }

    private fun write(glass: PaneGlass.Stored) {
        val prefs = prefs()
        when (surface) {
            SurfaceId.SEARCH_BAR -> viewModel.set(
                Pref.searchBarConfig, SearchBarPrefs.withDesktopBar(prefs) { it.withGlass(glass) }.searchBarConfig
            )
            SurfaceId.DRAWER_SEARCH_BAR -> viewModel.set(
                Pref.searchBarConfig, SearchBarPrefs.withDrawerBar(prefs) { it.withGlass(glass) }.searchBarConfig
            )
            else -> viewModel.setAll(GlassPrefs.folderEditWrites(prefs, glass, WindowBlur.isSupported(context)))
        }
    }

    val isOn: Boolean get() = PaneGlass.of(stored()) != null

    // The background slot's: the block goes with the others' slots.
    var shown: Boolean = true
        set(value) {
            field = value
            binding.styleGlassBlock.visibility = if (value) View.VISIBLE else View.GONE
        }

    private fun bind() {
        binding.styleGlassBlock.visibility = View.VISIBLE
        binding.glassGroup.check(if (isOn) R.id.glassOn else R.id.glassSolid)
        binding.glassGroup.addOnButtonCheckedListener { _, id, checked ->
            if (!checked || (id == R.id.glassOn) == isOn) return@addOnButtonCheckedListener
            write(PaneGlass.edit(stored(), on = id == R.id.glassOn))
            // The write lands later: the sheet goes by what was picked.
            render(id == R.id.glassOn)
            onGlass(id == R.id.glassOn)
        }
        binding.glassFrost.max = PaneGlass.FROST_MAX / PaneGlass.FROST_STEP
        binding.glassFrost.contentDescription = context.getString(R.string.glass_frost)
        binding.glassFrost.setOnSeekBarChangeListener(Seek { step, done ->
            val frost = step * PaneGlass.FROST_STEP
            show(binding.glassFrostLabel, binding.glassFrost, R.string.glass_frost, frostLabel(frost))
            if (done) write(PaneGlass.edit(stored(), frost = frost))
        })
        val blurs = surface == SurfaceId.FOLDER && WindowBlur.isSupported(context)
        listOf(binding.glassBlurLabel, binding.glassBlur).forEach {
            it.visibility = if (blurs) View.VISIBLE else View.GONE
        }
        binding.glassBlur.max = BackdropSettings.FULL_PERCENT
        binding.glassBlur.contentDescription = context.getString(R.string.folder_glass_blur_title)
        binding.glassBlur.setOnSeekBarChangeListener(Seek { percent, done ->
            val strength = BackdropSettings.strength(percent)
            show(
                binding.glassBlurLabel, binding.glassBlur, R.string.folder_glass_blur_title,
                BackdropSettings.label(context, strength)
            )
            if (done) viewModel.set(Pref.folderGlassBlur, strength)
        })
        binding.glassTintRow.setOnClickListener { pickTint() }
        render(isOn)
    }

    private fun render(on: Boolean) {
        val prefs = prefs()
        binding.glassOptions.visibility = if (on) View.VISIBLE else View.GONE
        val frost = PaneGlass.of(stored(prefs))?.frost ?: stored(prefs).frost
        binding.glassFrost.progress = frost / PaneGlass.FROST_STEP
        show(binding.glassFrostLabel, binding.glassFrost, R.string.glass_frost, frostLabel(frost))
        binding.glassBlur.progress = BackdropSettings.percent(prefs.folderGlassBlur)
        show(
            binding.glassBlurLabel, binding.glassBlur, R.string.folder_glass_blur_title,
            BackdropSettings.label(context, prefs.folderGlassBlur)
        )
        binding.glassTintValue.text = tintLabel(PaneGlass.tintText(stored(prefs)))
    }

    private fun pickTint() {
        val prefs = prefs()
        val palette = PaletteFactory.resolve(context, prefs.paletteSource, prefs.paletteSeed)
        val pick = ColorPick(
            R.string.glass_tint, PaneGlass.tintText(stored(prefs)), Color.TRANSPARENT,
            PaneGlass.TINT_STEP, PaneGlass.TINT_PICK_OPACITY, R.string.option_none
        )
        ColorSheet(context, palette, pick, prefs, null).show { tint ->
            write(PaneGlass.edit(stored(), tint = tint))
            binding.glassTintValue.text = tintLabel(tint)
        }
    }

    // A bar's value: on the line over it, and read out from the bar as that
    // line says it, not as a percent of the bar.
    private fun show(line: TextView, bar: SeekBar, title: Int, value: String) {
        line.text = context.getString(R.string.style_glass_value, context.getString(title), value)
        ViewCompat.setStateDescription(bar, value)
    }

    // Frost: Clear at none, Frosted at full, a percent between.
    private fun frostLabel(frost: Int): String = when (frost) {
        0 -> context.getString(R.string.icon_glass_clear)
        PaneGlass.FROST_MAX -> context.getString(R.string.icon_glass_frosted)
        else -> context.getString(R.string.opacity_percent, frost)
    }

    private fun tintLabel(stored: String): String =
        if (stored.isNotEmpty()) SettingsCatalogue.colorLabel(context, stored, Color.TRANSPARENT)
        else context.getString(R.string.option_none)

    // A bar: each step shown, the last one written.
    private class Seek(private val moved: (Int, Boolean) -> Unit) : SeekBar.OnSeekBarChangeListener {
        private var tracking = false

        override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
            if (!fromUser) return
            moved(progress, false)
            // No finger on it: an assistive change, with no release to write it.
            if (!tracking) SliderCommit.later(bar) { moved(bar.progress, true) }
        }

        override fun onStartTrackingTouch(bar: SeekBar) {
            tracking = true
        }

        override fun onStopTrackingTouch(bar: SeekBar) {
            tracking = false
            moved(bar.progress, true)
        }
    }

    companion object {
        private val SURFACES = setOf(SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.FOLDER)

        // The block, for a surface that has glass; null for the others.
        fun of(
            context: Context,
            viewModel: LauncherViewModel,
            surface: SurfaceId,
            binding: SheetStylePickerBinding,
            onGlass: (Boolean) -> Unit
        ): SheetGlass? = if (surface in SURFACES) {
            SheetGlass(context, viewModel, surface, binding, onGlass).also { it.bind() }
        } else {
            null
        }
    }
}
