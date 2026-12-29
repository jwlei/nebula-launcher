package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.ViewCompat
import com.supernova.launcher.R
import com.supernova.launcher.data.IconGlass
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PaneGlass
import com.supernova.launcher.data.Pref
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.BlurSupport
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.editSearchBars
import com.supernova.launcher.ui.settings.color.PickerRows
import com.supernova.launcher.ui.theme.PaletteFactory
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula (G3): in the colour sheet of the home and drawer search bars and
// the folder window, their background: Color (with the sheet's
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

    private val support = BlurSupport.of(context)

    // Nebula: the glass being edited, which the page's preview draws.
    val edit = SheetGlassEdit(surface, support.canBlur)

    private fun write(glass: PaneGlass.Stored) {
        edit.show(glass)
        when (surface) {
            SurfaceId.SEARCH_BAR -> viewModel.editSearchBars { copy(desktop = desktop.withGlass(glass)) }
            SurfaceId.DRAWER_SEARCH_BAR -> viewModel.editSearchBars { copy(drawer = drawer.withGlass(glass)) }
            else -> viewModel.setAll(edit.folderWrites(prefs(), glass))
        }
    }

    private fun current(): PaneGlass.Stored = edit.current(prefs())

    val isOn: Boolean get() = PaneGlass.of(current()) != null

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
            write(PaneGlass.edit(current(), on = id == R.id.glassOn))
            // The write lands later: the sheet goes by what was picked.
            render(id == R.id.glassOn)
            onGlass(id == R.id.glassOn)
        }
        binding.glassFrost.max = PaneGlass.FROST_MAX / PaneGlass.FROST_STEP
        binding.glassFrost.contentDescription = context.getString(R.string.glass_frost)
        binding.glassFrost.setOnSeekBarChangeListener(Seek { step, done ->
            val frost = step * PaneGlass.FROST_STEP
            show(binding.glassFrostLabel, binding.glassFrost, R.string.glass_frost, frostLabel(frost))
            // The preview follows the bar; the write waits for its release.
            val glass = PaneGlass.edit(current(), frost = frost)
            if (done) write(glass) else edit.show(glass)
        })
        val blurs = surface == SurfaceId.FOLDER && support.canBlur
        listOf(binding.glassBlurLabel, binding.glassBlur).forEach {
            it.visibility = if (blurs) View.VISIBLE else View.GONE
        }
        if (blurs) support.note?.let(::noteUnderBlur)
        binding.glassBlur.max = BackdropSettings.FULL_PERCENT
        binding.glassBlur.contentDescription = context.getString(R.string.folder_glass_blur_title)
        binding.glassBlur.setOnSeekBarChangeListener(Seek { percent, done ->
            val strength = BackdropSettings.strength(percent)
            show(
                binding.glassBlurLabel, binding.glassBlur, R.string.folder_glass_blur_title,
                BackdropSettings.label(context, strength)
            )
            edit.editedBlur = strength
            if (done) viewModel.set(Pref.folderGlassBlur, strength)
        })
        binding.glassTintRow.setOnClickListener { pickTint() }
        render(isOn)
    }

    // Why the blur doesn't show for now, under its bar.
    private fun noteUnderBlur(@StringRes note: Int) {
        val options = binding.glassBlur.parent as ViewGroup
        options.addView(PickerRows.noteLine(context, note), options.indexOfChild(binding.glassBlur) + 1)
    }

    private fun render(on: Boolean) {
        val prefs = prefs()
        binding.glassOptions.visibility = if (on) View.VISIBLE else View.GONE
        val glass = current()
        val frost = PaneGlass.of(glass)?.frost ?: glass.frost
        binding.glassFrost.progress = frost / PaneGlass.FROST_STEP
        show(binding.glassFrostLabel, binding.glassFrost, R.string.glass_frost, frostLabel(frost))
        val blur = edit.editedBlur ?: prefs.folderGlassBlur
        binding.glassBlur.progress = BackdropSettings.percent(blur)
        show(
            binding.glassBlurLabel, binding.glassBlur, R.string.folder_glass_blur_title,
            BackdropSettings.label(context, blur)
        )
        binding.glassTintValue.text = tintLabel(PaneGlass.tintText(glass))
    }

    private fun pickTint() {
        val prefs = prefs()
        val palette = PaletteFactory.resolve(context, prefs.paletteSource, prefs.paletteSeed)
        val pick = ColorPick(
            R.string.glass_tint, PaneGlass.tintText(current()), Color.TRANSPARENT,
            PaneGlass.TINT_STEP, PaneGlass.TINT_PICK_OPACITY, R.string.option_none
        )
        ColorSheet(context, palette, pick, prefs, null).show { tint ->
            write(PaneGlass.edit(current(), tint = tint))
            binding.glassTintValue.text = tintLabel(tint)
        }
    }

    // A bar's value: on the line over it, and read out from the bar as that
    // line says it, not as a percent of the bar.
    private fun show(line: TextView, bar: SeekBar, title: Int, value: String) {
        line.text = context.getString(R.string.style_glass_value, context.getString(title), value)
        ViewCompat.setStateDescription(bar, value)
    }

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

        // Whether glass draws the surface now, in place of its colour with
        // the opacity and blur.
        fun offered(surface: SurfaceId): Boolean = surface in SURFACES

        fun isDrawn(prefs: LauncherPrefs, surface: SurfaceId): Boolean {
            val bars = SearchBarConfig.decode(prefs.searchBarConfig)
            val glass = when (surface) {
                SurfaceId.SEARCH_BAR -> IconGlass.fromName(bars.desktop.glass)
                SurfaceId.DRAWER_SEARCH_BAR -> IconGlass.fromName(bars.drawer.glass)
                SurfaceId.FOLDER -> prefs.folderGlass
                else -> IconGlass.OFF
            }
            return glass != IconGlass.OFF
        }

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
