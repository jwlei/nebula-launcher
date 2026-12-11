package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.ui.theme.AccentTheme
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.widget.SeekBar
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.Steppers
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.color.ColorPickerPanel
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.PaletteFactory
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceAlpha
import com.supernova.launcher.ui.theme.SurfaceShapes
import com.supernova.launcher.ui.theme.ToneRamp

// Per-surface style editor: Surface/Text/Accent color slots, each picked in
// the colour picker (ColorPickerPanel), plus the surface's opacity.
// Every change persists through prefs.styleConfig immediately; the strip at
// the top re-resolves from a prefs copy so it always shows the real result.
object StylePickerSheet {

    private enum class Slot { SURFACE, TEXT, ACCENT }

    private val BAR_SURFACES = setOf(SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR)

    private fun barGlassOn(surfaceId: SurfaceId, prefs: com.supernova.launcher.data.LauncherPrefs): Boolean {
        val bars = com.supernova.launcher.ui.SearchBarConfig.decode(prefs.searchBarConfig)
        val glass = when (surfaceId) {
            SurfaceId.SEARCH_BAR -> bars.desktop.glass
            SurfaceId.DRAWER_SEARCH_BAR -> bars.drawer.glass
            else -> return false
        }
        return com.supernova.launcher.data.IconGlass.fromName(glass) != com.supernova.launcher.data.IconGlass.OFF
    }

    fun show(context: Context, viewModel: LauncherViewModel, surfaceId: SurfaceId, onDismiss: () -> Unit = {}) {
        val binding = SheetStylePickerBinding.inflate(LayoutInflater.from(context))
        val dialog = com.supernova.launcher.ui.Sheets.open(context)
        dialog.setContentView(binding.root)
        // Nebula: blur, the sample on the wallpaper, the settings colour.
        val backdrop = StyleSheetBackdrop(context, binding, viewModel, surfaceId)
        backdrop.paintSheet(dialog)

        val prefs = viewModel.state.value.prefs
        val fallbackSeed = AccentTheme.color(context, prefs)
        val palette = PaletteFactory.resolve(
            context, prefs.paletteSource, prefs.paletteSeed, fallbackSeed
        )
        val density = context.resources.displayMetrics.density

        var config = StyleConfig.decode(prefs.styleConfig)
        var style = config.styleFor(surfaceId)
        var slot = Slot.SURFACE

        // The surface's opacity, in percent, wherever it is kept
        // (SurfaceOpacity). A glass bar draws its own, so it has none here.
        val hasOpacity = surfaceId in SurfaceOpacity.SURFACES &&
            !(surfaceId in BAR_SURFACES && barGlassOn(surfaceId, prefs))
        var opacity = if (hasOpacity) SurfaceOpacity.percent(context, prefs, surfaceId) else FULL_OPACITY

        binding.styleTitle.setText(EnumLabels.of(surfaceId))

        val stripDot = GradientDrawable().apply { shape = GradientDrawable.OVAL }
        binding.stripAccent.background = stripDot

        fun persist() {
            config = config.with(surfaceId, style)
            viewModel.set(Pref.styleConfig, config.encode())
        }

        // A drag saves once it settles, not on every step.
        val persistLater = Runnable { persist() }
        fun persistSoon() {
            binding.root.removeCallbacks(persistLater)
            binding.root.postDelayed(persistLater, CUSTOM_SAVE_DELAY_MS)
        }

        fun activeSpec(): ColorSpec = when (slot) {
            Slot.SURFACE -> style.surface
            Slot.TEXT -> style.text
            Slot.ACCENT -> style.accent
        }

        fun setActiveSpec(spec: ColorSpec) {
            style = when (slot) {
                Slot.SURFACE -> style.copy(surface = spec)
                Slot.TEXT -> style.copy(text = spec)
                Slot.ACCENT -> style.copy(accent = spec)
            }
        }

        // Styles memoizes on the config string, so resolving a candidate
        // copy is how the strip previews the edit end to end. An opacity
        // kept outside the style (SurfaceOpacity.handles) stands in by its
        // value here, its write still on its way.
        fun resolvedNow(): com.supernova.launcher.ui.theme.ResolvedSurface {
            val base = if (SurfaceOpacity.handles(surfaceId)) {
                SurfaceOpacity.preview(prefs, surfaceId, opacity)
            } else {
                prefs
            }
            val resolved = Styles.resolve(
                context, base.copy(styleConfig = config.with(surfaceId, style).encode())
            ).of(surfaceId)
            // The home bar draws its own opacity over the style's colour.
            if (surfaceId != SurfaceId.SEARCH_BAR) return resolved
            val alpha = opacity * ALPHA_MAX / FULL_OPACITY
            return com.supernova.launcher.ui.theme.ResolvedSurface(
                (alpha shl ALPHA_SHIFT) or (resolved.surface and RGB), resolved.text, resolved.accent,
                resolved.cornerRadiiDp, resolved.textPicked, resolved.outline
            )
        }

        fun renderStrip() {
            val resolved = resolvedNow()
            binding.stripSurface.background = SurfaceShapes.background(
                resolved.surface,
                resolved.cornerRadiiDp?.let { dpArr -> FloatArray(4) { dpArr[it] * density } },
                context.dp(14).toFloat()
            )
            backdrop.decorate()
            binding.stripText.setTextColor(resolved.text)
            stripDot.setColor(resolved.accent)
        }

        lateinit var panel: ColorPickerPanel

        // The picker starts from the slot's colour as drawn, and the
        // Surface slot's opacity.
        fun showPanel() {
            val resolved = resolvedNow()
            val color = when (slot) {
                Slot.SURFACE -> resolved.surface
                Slot.TEXT -> resolved.text
                Slot.ACCENT -> resolved.accent
            }
            // Nebula: the text and the accent have an opacity of their own.
            panel.opacityShown = slot != Slot.SURFACE || hasOpacity
            val shownOpacity = when (slot) {
                Slot.SURFACE -> opacity
                Slot.TEXT -> SurfaceAlpha.percent(style.textAlpha)
                Slot.ACCENT -> SurfaceAlpha.percent(style.accentAlpha)
            }
            panel.show(color or OPAQUE, shownOpacity)
        }

        // A surface whose opacity is its style's colour's own (the home
        // screen clear by default, the drawer's field a faint tint) shows
        // the colour's: a colour picked without an opacity is drawn solid.
        fun followColourOpacity() {
            if (!hasOpacity || SurfaceOpacity.handles(surfaceId) || style.alpha != null) return
            opacity = (resolvedNow().surface ushr ALPHA_SHIFT) * FULL_OPACITY / ALPHA_MAX
            panel.showOpacity(opacity)
        }

        fun onPick(spec: ColorSpec, live: Boolean) {
            setActiveSpec(spec)
            if (live) {
                // The strip resolves the copy, so it can run ahead of the save.
                config = config.with(surfaceId, style)
                persistSoon()
            } else {
                binding.root.removeCallbacks(persistLater)
                persist()
            }
            followColourOpacity()
            renderStrip()
        }

        // The opacity: kept outside the style (the Dock's, the drawer's, the
        // home bar's), else as the style's alpha. A drag shows at once and
        // is written once it ends.
        fun applyOpacity(percent: Int, live: Boolean) {
            if (slot != Slot.SURFACE) {
                style = if (slot == Slot.TEXT) {
                    style.copy(textAlpha = SurfaceAlpha.of(percent))
                } else {
                    style.copy(accentAlpha = SurfaceAlpha.of(percent))
                }
                if (!live) persist()
                renderStrip()
                return
            }
            opacity = percent
            if (SurfaceOpacity.handles(surfaceId)) {
                if (!live) {
                    // The page's own slider holds it; one stored here
                    // before goes, or it would override that for good.
                    SurfaceOpacity.setPref(viewModel, surfaceId, percent)
                    style = style.copy(alpha = null)
                }
            } else {
                style = style.copy(alpha = percent / FULL_OPACITY.toFloat())
            }
            if (!live) persist()
            renderStrip()
        }

        panel = ColorPickerPanel(context, binding.colorPanel, palette, object : ColorPickerPanel.Listener {
            override fun onColor(spec: ColorSpec, live: Boolean) = onPick(spec, live)
            override fun onOpacity(percent: Int, live: Boolean) = applyOpacity(percent, live)
            override fun onDone() = dialog.dismiss()
        })
        panel.isSelected = { candidate ->
            val spec = activeSpec()
            if (candidate.fixed != null) {
                candidate.fixed.equals(spec.fixed, ignoreCase = true)
            } else {
                spec.fixed == null && spec.role == candidate.role && spec.tone != null &&
                    ToneRamp.indexOfTone(spec.tone) == ToneRamp.indexOfTone(candidate.tone!!)
            }
        }

        fun slotButtonId(target: Slot): Int = when (target) {
            Slot.SURFACE -> R.id.slotSurface
            Slot.TEXT -> R.id.slotText
            Slot.ACCENT -> R.id.slotAccent
        }

        fun renderSlotButtons() {
            val id = slotButtonId(slot)
            if (binding.slotGroup.checkedButtonId != id) binding.slotGroup.check(id)
        }

        // Minimum contrast: 0 to 60 tones in steps of 5, 0 being off.
        fun renderContrast() {
            binding.contrastRow.visibility =
                if (slot == Slot.TEXT) android.view.View.VISIBLE else android.view.View.GONE
            val value = style.minContrast ?: 0
            binding.contrastValue.text = if (value == 0) {
                context.getString(R.string.mode_off)
            } else {
                context.getString(R.string.style_min_contrast_value, value)
            }
            binding.contrastSeek.progress = value / CONTRAST_STEP
        }
        binding.contrastSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                style = style.copy(minContrast = (progress * CONTRAST_STEP).takeIf { it > 0 })
                persist()
                renderContrast()
                renderStrip()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })

        // The bar's minus and plus: a tone at a time, held to run on, and
        // the write waits for the press to end.
        fun stepContrast(delta: Int): Boolean {
            val current = style.minContrast ?: 0
            val target = (current + delta).coerceIn(0, binding.contrastSeek.max * CONTRAST_STEP)
            if (target == current) return false
            style = style.copy(minContrast = target.takeIf { it > 0 })
            renderContrast()
            renderStrip()
            return true
        }
        nameSteppers(context, binding.contrastDown, binding.contrastUp, R.string.style_min_contrast)
        Steppers.hold(binding.contrastDown, { stepContrast(-CONTRAST_STEP) }, { persist() })
        Steppers.hold(binding.contrastUp, { stepContrast(CONTRAST_STEP) }, { persist() })

        fun selectSlot(target: Slot) {
            slot = target
            renderSlotButtons()
            renderContrast()
            showPanel()
        }

        binding.slotGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val target = Slot.entries.first { slotButtonId(it) == checkedId }
            if (target != slot) selectSlot(target)
        }
        // Default puts back what the slot's page shows besides the colour:
        // the opacity on Surface (#298), the minimum contrast on Text (#349).
        binding.styleDefault.setOnClickListener {
            if (slot == Slot.TEXT) style = style.copy(minContrast = null, textAlpha = null)
            if (slot == Slot.ACCENT) style = style.copy(accentAlpha = null)
            if (slot == Slot.SURFACE) {
                style = style.copy(alpha = null)
                if (SurfaceOpacity.handles(surfaceId)) {
                    opacity = SurfaceOpacity.effective(com.supernova.launcher.data.LauncherPrefs(), surfaceId)
                    SurfaceOpacity.setPref(viewModel, surfaceId, opacity)
                }
            }
            onPick(ColorSpec(), live = false)
            renderContrast()
            showPanel()
        }
        dialog.setOnDismissListener {
            if (binding.root.removeCallbacks(persistLater)) persist()
            panel.remember()
            onDismiss()
        }

        if (surfaceId == SurfaceId.HOME) {
            // A background behind the icons: a color and how much of the
            // wallpaper it hides, and nothing that needs text.
            listOf(
                binding.slotGroup, binding.stripText, binding.stripAccent, binding.contrastRow
            ).forEach { it.visibility = android.view.View.GONE }
        }
        if (surfaceId == SurfaceId.DOCK) {
            // The dock's Text colours its labels on a plate; nothing on it
            // takes an accent.
            listOf(binding.slotAccent, binding.stripAccent).forEach { it.visibility = android.view.View.GONE }
        }
        if (surfaceId in BAR_SURFACES && barGlassOn(surfaceId, prefs)) {
            binding.styleGlassNote.visibility = android.view.View.VISIBLE
        }
        renderSlotButtons()
        renderContrast()
        renderStrip()
        showPanel()
        dialog.show()
    }

    // A stepper pair read out as the bar it belongs to.
    internal fun nameSteppers(
        context: Context,
        down: android.view.View,
        up: android.view.View,
        @androidx.annotation.StringRes label: Int
    ) {
        val name = context.getString(label)
        down.contentDescription = context.getString(R.string.a11y_decrease, name)
        up.contentDescription = context.getString(R.string.a11y_increase, name)
    }

    private const val OPAQUE = 0xFF000000.toInt()
    private const val CUSTOM_SAVE_DELAY_MS = 300L
    private const val CONTRAST_STEP = 5
    private const val FULL_OPACITY = 100
    private const val ALPHA_SHIFT = 24
    private const val ALPHA_MAX = 255
    private const val RGB = 0x00FFFFFF
}
