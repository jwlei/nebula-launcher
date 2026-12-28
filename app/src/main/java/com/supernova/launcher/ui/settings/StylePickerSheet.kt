package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.ui.theme.GradientDirection
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.widget.SeekBar
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.StepperSpeech
import com.supernova.launcher.ui.Steppers
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.color.ColorPickerPanel
import com.supernova.launcher.ui.settings.preview.ShownFolder
import com.supernova.launcher.ui.settings.preview.ShownWidget
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.Contrast
import com.supernova.launcher.ui.theme.generalOn
import com.supernova.launcher.ui.theme.gradientPick
import com.supernova.launcher.ui.theme.MaterialOverrides
import com.supernova.launcher.ui.theme.PaletteFactory
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceAlpha
import com.supernova.launcher.ui.theme.SurfaceGradients
import com.supernova.launcher.ui.theme.SurfaceShapes
import com.supernova.launcher.ui.theme.SurfaceStyle
import com.supernova.launcher.ui.theme.ThemeDefaults
import com.supernova.launcher.ui.theme.ThemedColors
import com.supernova.launcher.ui.theme.ToneRamp
import com.supernova.launcher.ui.theme.inMode
import com.supernova.launcher.ui.theme.pickedIn
import com.supernova.launcher.ui.theme.splitByMode
import kotlin.math.roundToInt

// Per-surface style editor: Surface/Text/Accent color slots, each picked in
// the colour picker (ColorPickerPanel), plus the surface's opacity. Nebula:
// with a group, it edits that kind's general style (StyleConfig.general)
// instead, opacity and blur included, on its sample surface.
// The strip at the top re-resolves from a prefs copy to preview edits.
object StylePickerSheet {

    // Nebula: a style kept outside the config, edited here as the surface's
    // own would be: one folder's (FolderLook.style), one widget's look
    // (WidgetLookRows). opened: what it has, null for none yet, which starts
    // from the surface as drawn; slots: which colours it has; save: the
    // whole style, on each change.
    class OwnStyle(
        val title: CharSequence,
        val opened: SurfaceStyle?,
        val slots: Slots = Slots.ALL,
        // Nebula: the one it is, for the page's preview in the sheet; null
        // shows the sample.
        val preview: ItemPreview? = null,
        // Nebula: the whole style while a pick is still under the finger,
        // for one the preview reads where it is kept (a widget's look);
        // null for one the preview's prefs carry (a folder's).
        val shown: ((SurfaceStyle) -> Unit)? = null,
        val save: (SurfaceStyle) -> Unit
    ) : Edited {
        // All three; a widget's background and content colour (no accent,
        // nor a minimum contrast), which is a Clock's text, solid (its
        // opacity is a row of its page), or a tint over all another app's
        // widget shows; a Blur panel's background alone.
        enum class Slots(
            @androidx.annotation.StringRes val text: Int = R.string.style_slot_text,
            val textOpacity: Boolean = true
        ) {
            ALL,
            SURFACE_TEXT,
            SURFACE_SOLID_TEXT(textOpacity = false),
            SURFACE_TINT(R.string.style_slot_tint),
            SURFACE;

            val pair: Boolean get() = this != ALL && this != SURFACE
        }
    }

    // Nebula: one folder or widget in the sheet's preview, as its page's
    // own preview draws it (ItemPage): shown gives the prefs it is drawn
    // with, the style picked so far over its own (null: as it is kept).
    class ItemPreview(
        val shown: (LauncherPrefs, SurfaceStyle?) -> LauncherPrefs,
        val widget: ShownWidget? = null,
        val folder: () -> ShownFolder? = { null }
    )

    // Nebula: what the sheet edits besides a surface's own style (null): a
    // kind's general style, or one kept outside the config (OwnStyle).
    sealed interface Edited

    class General(val group: SurfaceGroup) : Edited

    private enum class Slot { SURFACE, TEXT, ACCENT }

    fun show(
        context: Context,
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        onDismiss: () -> Unit = {},
        edited: Edited? = null
    ) {
        val group = (edited as? General)?.group
        val own = edited as? OwnStyle
        val surfaceId = group?.sample ?: surface
        val binding = SheetStylePickerBinding.inflate(LayoutInflater.from(context))
        val dialog = com.supernova.launcher.ui.Sheets.open(context)
        dialog.setContentView(binding.root)
        val prefs = viewModel.state.value.prefs
        // Nebula: blur, the sample on the wallpaper, the settings colour. A
        // general style keeps its blur with the rest of it (onBlur, below),
        // as a surface without a blur pref does.
        var onBlur: (Int) -> Unit = {}
        val openedBlur = own?.let { it.opened?.blur ?: BackdropStrength.of(prefs, surfaceId) }
            ?: group?.let { BackdropStrength.of(prefs, it) }
            ?: BackdropStrength.of(prefs, surfaceId).takeIf { surfaceId.blurInStyle }
        var onBlurLive: (Int) -> Unit = {}
        val styleBlur = openedBlur?.let {
            StyleSheetBackdrop.StyleBlur(it, shown = { b -> onBlurLive(b) }) { b -> onBlur(b) }
        }
        val backdrop = StyleSheetBackdrop(context, binding, viewModel, surfaceId, styleBlur, edited)
        backdrop.paintSheet(dialog)

        val palette = PaletteFactory.resolve(context, prefs.paletteSource, prefs.paletteSeed)
        val density = context.resources.displayMetrics.density

        var config = StyleConfig.decode(prefs.styleConfig)
        // Nebula: the colours are the mode's the sheet is open in (ModeColors).
        val night = ThemedColors.isNight(context)
        val openedWhole = own?.let { it.opened ?: ownStart(context, prefs, config, surfaceId) }
            ?: group?.let { MaterialOverrides.editedGeneral(config, it) } ?: MaterialOverrides.edited(config, surfaceId)
        var style = openedWhole.inMode(night)
        var slot = Slot.SURFACE

        // The edited style put back: the surface's own, or the general one.
        // With Material You on, the colours picked go over it.
        fun stored(into: StyleConfig): StyleConfig {
            val whole = openedWhole.pickedIn(night, style)
            if (own != null) return MaterialOverrides.withEdited(into.withOwn(surfaceId, true), surfaceId, whole)
            return group?.let { MaterialOverrides.withEditedGeneral(into, it, whole) }
                ?: MaterialOverrides.withEdited(into, surfaceId, whole)
        }

        // A general style keeps its opacity in the style, as most surfaces do.
        val ownPref = group == null && own == null && SurfaceOpacity.handles(surfaceId)

        // The surface's opacity, in percent, wherever it is kept
        // (SurfaceOpacity). A glass bar draws its own, so it has none here.
        // Nebula (G3): set in the sheet too (SheetGlass), so read as it goes.
        var glass = group == null && SheetGlass.isDrawn(prefs, surfaceId)
        fun hasOpacity() = group != null || surfaceId in SurfaceOpacity.SURFACES && !glass
        var opacity = when {
            !hasOpacity() -> FULL_OPACITY
            own != null -> style.alpha?.let { (it * FULL_OPACITY).roundToInt() }
                ?: SurfaceOpacity.percent(context, prefs, surfaceId)
            group != null -> style.alpha?.let { (it * FULL_OPACITY).toInt() }
                ?: SurfaceOpacity.percent(
                    context, prefs.copy(styleConfig = config.withOwn(surfaceId, false).encode()), surfaceId
                )
            else -> SurfaceOpacity.percent(context, prefs, surfaceId)
        }

        TitleFit.watch(binding.styleTitle)
        // Nebula: the mode in the title only where a pick is for it alone,
        // on a style with colours of its own by night (pickedIn).
        val title = own?.title ?: context.getString(group?.let(EnumLabels::of) ?: EnumLabels.of(surfaceId))
        binding.styleTitle.text = if (openedWhole.splitByMode) {
            context.getString(
                R.string.style_title_in_mode, title,
                context.getString(if (night) R.string.theme_dark else R.string.theme_light)
            )
        } else {
            title
        }

        // Nebula: the parts this kind's style doesn't reach, whatever the sample shows.
        group?.let { KindReach.of(viewModel, prefs, it).unreached(context) }?.let {
            binding.styleReach.text = it
            binding.styleReach.visibility = android.view.View.VISIBLE
        }

        // Nebula (E3): what the sheet opened on, for Revert, which shows
        // once the colours or the opacity have moved from it.
        val openedStyle = style
        val openedOpacity = opacity
        fun showRevert() {
            // Nebula: a blur kept in the surface's pref moved too (#15).
            val moved = style != openedStyle || opacity != openedOpacity || backdrop.blurMoved
            binding.styleRevert.visibility = if (moved) android.view.View.VISIBLE else android.view.View.INVISIBLE
        }
        backdrop.onMoved = ::showRevert

        val stripDot = GradientDrawable().apply { shape = GradientDrawable.OVAL }
        binding.stripAccent.background = stripDot

        // Nebula: an opacity kept in its pref still to be written: a hex
        // typed with one is saved as it rests, its colour and opacity both.
        var opacityUnsaved = false
        fun persist() {
            if (opacityUnsaved) SurfaceOpacity.setPref(viewModel, surfaceId, opacity)
            opacityUnsaved = false
            config = stored(config)
            val whole = openedWhole.pickedIn(night, style)
            if (own != null) own.save(whole) else viewModel.set(Pref.styleConfig, config.encode())
            // Nebula: a widget's look is kept outside the prefs: its preview
            // is drawn again from what was just saved.
            if (own?.preview?.widget != null) backdrop.redraw()
        }
        // Off is kept as 0: it turns the surfaces' own blur off too.
        onBlur = { blur ->
            style = style.copy(blur = blur)
            persist()
            showRevert()
        }

        // Nebula: the edit as it stands on an own style's item, before it
        // is saved (OwnStyle.shown).
        fun showLive(now: SurfaceStyle = style) {
            own?.shown?.invoke(openedWhole.pickedIn(night, now))
        }
        onBlurLive = { blur -> showLive(style.copy(blur = blur)) }

        // A drag saves once it settles, not on every step.
        val saving = PendingSave({ save ->
            binding.root.removeCallbacks(save)
            binding.root.postDelayed(save, CUSTOM_SAVE_DELAY_MS)
        }) { persist() }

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
        // Nebula: the Glass block's edit (SheetGlass.shownOn), set once it is
        // made below; its writes land later, and the opened prefs never had it.
        var glassShown: (com.supernova.launcher.data.LauncherPrefs) -> com.supernova.launcher.data.LauncherPrefs =
            { it }
        fun candidatePrefs(): com.supernova.launcher.data.LauncherPrefs {
            val opened = glassShown(prefs)
            val base = if (ownPref) {
                SurfaceOpacity.preview(opened, surfaceId, opacity)
            } else {
                opened
            }
            // A general style shows on its sample as if that followed it.
            val candidate = stored(config).let { if (group != null) it.generalOn(surfaceId) else it }
            return base.copy(styleConfig = candidate.encode())
        }
        // The page's preview in the sheet shows the edit as it stands.
        // Nebula: one folder's or widget's, that one with the picks over it.
        val item = own?.preview
        backdrop.livePrefs = if (item == null) {
            ::candidatePrefs
        } else {
            { item.shown(viewModel.state.value.prefs, openedWhole.pickedIn(night, style)) }
        }

        fun resolvedNow(): com.supernova.launcher.ui.theme.ResolvedSurface {
            val resolved = Styles.resolve(context, candidatePrefs()).of(surfaceId)
            // The home bar draws its own opacity over the style's colour.
            if (surfaceId != SurfaceId.SEARCH_BAR || group != null) return resolved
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
            ).apply {
                // The resolve just above set which surfaces are the gradient.
                SurfaceGradients.fill(this as? android.graphics.drawable.GradientDrawable, surfaceId, resolved.surface)
            }
            backdrop.decorate()
            binding.stripText.setTextColor(resolved.text)
            stripDot.setColor(resolved.accent)
            showRevert()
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
            // Nebula: the text and the accent have an opacity of their own;
            // the surface can be the wallpaper gradient.
            panel.opacityShown = when (slot) {
                Slot.SURFACE -> hasOpacity()
                Slot.TEXT -> own?.slots?.textOpacity != false
                Slot.ACCENT -> true
            }
            panel.offersGradient = slot == Slot.SURFACE
            panel.gradientLight = activeSpec().gradientLight
            panel.gradientDirection = activeSpec().gradientPick()?.direction ?: GradientDirection.DEFAULT
            val shownOpacity = when (slot) {
                Slot.SURFACE -> opacity
                Slot.TEXT -> SurfaceAlpha.percent(style.textAlpha)
                Slot.ACCENT -> SurfaceAlpha.percent(style.accentAlpha)
            }
            panel.show(color or OPAQUE, shownOpacity)
            // Nebula: glass is drawn from its frost and tint alone, so no
            // colour picked under them would show, nor its note hold. One
            // folder's own colours have no glass to set in their place.
            val colored = slot != Slot.SURFACE || !glass || own != null
            listOf(
                binding.colorPanel to true,
                binding.styleGlassNote to (config.material && StyleCopy.inPalette(surfaceId))
            ).forEach { (view, has) ->
                view.visibility = if (colored && has) android.view.View.VISIBLE else android.view.View.GONE
            }
        }

        // A surface whose opacity is its style's colour's own (the home
        // screen clear by default, the drawer's field a faint tint) shows
        // the colour's: a colour picked without an opacity is drawn solid.
        fun followColourOpacity() {
            if (!hasOpacity() || ownPref || style.alpha != null) return
            opacity = (resolvedNow().surface ushr ALPHA_SHIFT) * FULL_OPACITY / ALPHA_MAX
            panel.showOpacity(opacity)
        }

        fun onPick(spec: ColorSpec, live: Boolean) {
            setActiveSpec(spec)
            if (live) {
                // The strip resolves the copy, so it can run ahead of the save.
                config = stored(config)
                showLive()
                saving.later()
            } else {
                saving.now()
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
                if (live) showLive() else persist()
                renderStrip()
                return
            }
            opacity = percent
            if (ownPref) {
                // Its pref holds it (SurfaceOpacity); one stored here before
                // goes, or it would override that for good. From the first
                // step of a drag: it would hold the preview still too.
                style = style.copy(alpha = null)
                opacityUnsaved = true
            } else {
                style = style.copy(alpha = percent / FULL_OPACITY.toFloat())
            }
            if (live) showLive() else persist()
            renderStrip()
        }

        panel = ColorPickerPanel(context, binding.colorPanel, palette, object : ColorPickerPanel.Listener {
            override fun onColor(spec: ColorSpec, live: Boolean) = onPick(spec, live)
            override fun onOpacity(percent: Int, live: Boolean) = applyOpacity(percent, live)
        })
        // Blur sits under the picker's Opacity.
        backdrop.placeBlur(binding.colorPanel.findViewById(R.id.colorOpacityLine))
        panel.isSelected = { candidate ->
            val spec = activeSpec()
            if (candidate.gradient || spec.gradient) {
                candidate.gradient && spec.gradient && candidate.gradientIndex == spec.gradientIndex
            } else if (candidate.fixed != null) {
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
            // Nebula: Default is the open slot's alone, and says so where
            // there are slots to choose from.
            if (binding.slotGroup.visibility != android.view.View.VISIBLE) return
            val open = binding.root.findViewById<android.widget.TextView>(id).text
            val name = context.getString(R.string.color_default_for, open)
            binding.styleDefault.contentDescription = name
            binding.styleDefault.tooltipText = name
        }

        // Minimum contrast: 0 to 60 tones, a tone at a time, 0 being off.
        fun renderContrast() {
            val contrast = slot == Slot.TEXT && own?.slots?.pair != true
            binding.contrastRow.visibility = if (contrast) android.view.View.VISIBLE else android.view.View.GONE
            val value = style.minContrast ?: 0
            binding.contrastValue.text = if (value == 0) {
                context.getString(R.string.mode_off)
            } else {
                value.toString()
            }
            binding.contrastSeek.progress = value / CONTRAST_STEP
            // Read out as the row shows it, on the bar and on its steppers.
            androidx.core.view.ViewCompat.setStateDescription(binding.contrastSeek, binding.contrastValue.text)
            StepperSpeech.state(binding.contrastDown, binding.contrastUp, binding.contrastValue.text)
        }
        // Nebula: from the constant, not the layout: a bar's length written there
        // stayed at 12 when the step went from 5 tones to 1.
        binding.contrastSeek.max = Contrast.MAX_TONES / CONTRAST_STEP
        // Nebula: a drag is shown as it goes and saved as it ends, if it moved;
        // a change with no finger on the bar has no end, so once it rests.
        binding.contrastSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            private var tracking = false
            private var grabbed: Int? = null

            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                style = style.copy(minContrast = (progress * CONTRAST_STEP).takeIf { it > 0 })
                renderContrast()
                renderStrip()
                if (!tracking) SliderCommit.later(seekBar) { persist() }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {
                tracking = true
                grabbed = style.minContrast
            }

            override fun onStopTrackingTouch(seekBar: SeekBar) {
                tracking = false
                if (style.minContrast != grabbed) persist()
            }
        })

        // The bar's minus and plus: a tone at a time, held to run on, and
        // the write waits for the press to end.
        fun stepContrast(delta: Int): Boolean {
            val current = style.minContrast ?: 0
            val target = (current + delta).coerceIn(0, Contrast.MAX_TONES)
            if (target == current) return false
            style = style.copy(minContrast = target.takeIf { it > 0 })
            renderContrast()
            renderStrip()
            return true
        }
        nameSteppers(context, binding.contrastDown, binding.contrastUp, R.string.style_min_contrast)
        binding.contrastSeek.contentDescription = context.getString(R.string.style_min_contrast)
        Steppers.hold(binding.contrastDown, { stepContrast(-CONTRAST_STEP) }, { persist() })
        Steppers.hold(binding.contrastUp, { stepContrast(CONTRAST_STEP) }, { persist() })
        // The steppers take a touch a little around them too, short of the
        // bar, as a settings slider's do: their section is the room they grow in.
        com.supernova.launcher.ui.TouchRoom.attach(
            binding.contrastDown.parent.parent as android.view.ViewGroup,
            others = { listOf(binding.contrastSeek) }
        ) { listOf(binding.contrastDown, binding.contrastUp) }

        // Nebula (G3): Color or Glass, on the background slot of a bar or
        // the folder window; not for one folder's own colours.
        val sheetGlass = if (group == null && own == null) {
            SheetGlass.of(context, viewModel, surfaceId, binding) { on ->
                glass = on
                backdrop.blurShown = slot == Slot.SURFACE && !on
                showPanel()
            }
        } else {
            null
        }
        // Nebula: the page's preview wears the glass as it is picked or dragged.
        sheetGlass?.let { block ->
            glassShown = block.edit::shownOn
            block.edit.onChange = { renderStrip() }
        }

        fun selectSlot(target: Slot) {
            slot = target
            sheetGlass?.shown = target == Slot.SURFACE
            backdrop.blurShown = target == Slot.SURFACE && !glass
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
        // Nebula: all as the preset has it (ThemeDefaults), the blur too.
        binding.styleDefault.setOnClickListener {
            val whole = group?.let { ThemeDefaults.general(config, it) } ?: ThemeDefaults.style(config, surfaceId)
            val theme = whole.inMode(night)
            if (slot == Slot.TEXT) style = style.copy(minContrast = theme.minContrast, textAlpha = theme.textAlpha)
            if (slot == Slot.ACCENT) style = style.copy(accentAlpha = theme.accentAlpha)
            if (slot == Slot.SURFACE) {
                style = style.copy(alpha = theme.alpha.takeUnless { ownPref })
                if (ownPref) {
                    opacity = SurfaceOpacity.default(theme, surfaceId)
                    SurfaceOpacity.setPref(viewModel, surfaceId, opacity)
                } else if (hasOpacity()) {
                    opacity = theme.alpha?.let { (it * FULL_OPACITY).roundToInt() } ?: opacity
                }
                if (group != null && theme.blur == null) {
                    // Each surface's own again.
                    style = style.copy(blur = null)
                    backdrop.takeBlur(BackdropStrength.of(candidatePrefs(), group), keep = false)
                } else if (!glass) {
                    backdrop.takeBlur(theme.blur.takeIf { group != null } ?: ThemeDefaults.blur(config, surfaceId))
                }
            }
            val spec = when (slot) {
                Slot.SURFACE -> theme.surface
                Slot.TEXT -> theme.text
                Slot.ACCENT -> theme.accent
            }
            onPick(spec, live = false)
            renderContrast()
            showPanel()
        }
        binding.styleRevert.setOnClickListener {
            style = openedStyle
            if (ownPref && opacity != openedOpacity) SurfaceOpacity.setPref(viewModel, surfaceId, openedOpacity)
            opacity = openedOpacity
            backdrop.revertBlur()
            saving.now()
            renderContrast()
            renderStrip()
            showPanel()
        }
        // Nebula: another surface's colours, opacity and blur on this one.
        val copyFrom = binding.colorPanel.findViewById<android.view.View>(R.id.colorCopyFrom)
        val copies = StyleCopy.offeredFor(surfaceId)
        copyFrom.visibility = if (copies) android.view.View.VISIBLE else android.view.View.GONE
        copyFrom.setOnClickListener {
            val sheet = StyleCopySheet(context, viewModel.state.value.prefs, surfaceId, group, keepSelf = own != null)
            sheet.show { look ->
                opacity = if (hasOpacity()) look.opacity else opacity
                val alpha = (opacity / FULL_OPACITY.toFloat()).takeIf { hasOpacity() && !ownPref }
                val copied = if (surfaceId == SurfaceId.HOME) look.ontoFill(style) else look.onto(style)
                style = copied.copy(alpha = alpha)
                if (ownPref) SurfaceOpacity.setPref(viewModel, surfaceId, opacity)
                saving.now()
                backdrop.takeBlur(look.blur)
                renderContrast()
                renderStrip()
                showPanel()
            }
        }
        dialog.setOnDismissListener {
            // Nebula: only a pick's save still to come. One on every close
            // gave a folder that was only looked at a style of its own.
            saving.close()
            panel.remember()
            onDismiss()
        }

        if (group == null && surfaceId == SurfaceId.HOME || own?.slots == OwnStyle.Slots.SURFACE) {
            // A background behind the icons: a color and how much of the
            // wallpaper it hides, and nothing that needs text.
            listOf(
                binding.slotGroup, binding.stripText, binding.stripAccent, binding.contrastRow
            ).forEach { it.visibility = android.view.View.GONE }
        }
        if (group == null && (surfaceId in NO_ACCENT) || own?.slots?.pair == true) {
            // The dock's Text colours its labels on a plate; nothing on it
            // takes an accent, nor on Search by index or its buttons.
            listOf(binding.slotAccent, binding.stripAccent).forEach { it.visibility = android.view.View.GONE }
        }
        own?.let { binding.slotText.setText(it.slots.text) }
        if (glass) backdrop.blurShown = false
        // Nebula: a colour picked wins over Material You, for a kind as for
        // one surface (MaterialOverrides); Default goes back to it.
        // Shown by showPanel.
        binding.styleGlassNote.setText(R.string.material_sheet_pick)
        renderSlotButtons()
        renderContrast()
        renderStrip()
        showPanel()
        dialog.show()
    }

    // A folder's own style as it starts: the Folder style as drawn, with its
    // opacity and blur, so nothing moves until something is picked.
    private fun ownStart(
        context: Context,
        prefs: com.supernova.launcher.data.LauncherPrefs,
        config: StyleConfig,
        surface: SurfaceId
    ): SurfaceStyle = MaterialOverrides.worn(config, surface).copy(
        alpha = SurfaceOpacity.percent(context, prefs, surface) / FULL_OPACITY.toFloat(),
        blur = BackdropStrength.of(prefs, surface)
    )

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

    private val NO_ACCENT = setOf(
        SurfaceId.DOCK, SurfaceId.INDEX, SurfaceId.INDEX_TILE, SurfaceId.LIST_PANEL, SurfaceId.LIST_APPS,
        SurfaceId.DRAWER_DOCK
    )
    private const val OPAQUE = 0xFF000000.toInt()
    private const val CUSTOM_SAVE_DELAY_MS = 300L
    private const val CONTRAST_STEP = 1
    private const val FULL_OPACITY = 100
    private const val ALPHA_SHIFT = 24
    private const val ALPHA_MAX = 255
    private const val RGB = 0x00FFFFFF
}
