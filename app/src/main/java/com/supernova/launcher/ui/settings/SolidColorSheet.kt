package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.textSizeOf
import com.supernova.launcher.ui.settings.color.ColorPickerPanel
import com.supernova.launcher.ui.settings.color.Presets
import com.supernova.launcher.ui.settings.preview.SettingsWindowPreview
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.SurfaceShapes
import com.supernova.launcher.ui.theme.TonalPalette

// Nebula: one solid colour for a setting that has no opacity (the accent,
// the palette's own colour), in the colour picker (ColorPickerPanel) under
// a sample: the colour as text and as a dot on a raised surface. A colour
// is saved once it settles (a drag let go, a swatch, the sheet closing on a
// typed hex); presets, when given, go to onPreset by key. A follow
// option (the accent's system colour) is a switch over the sample: on, it
// follows; a colour picked turns it off.
class SolidColorSheet(
    private val context: Context,
    private val palette: TonalPalette,
    private val pick: SolidColorPick,
    private val prefs: LauncherPrefs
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

    // The colour the sample shows, kept when the follow switch goes off.
    private var shown = pick.current
    private val followSwitch = pick.follow?.let { SwitchCompat(context) }
    private var window: SettingsWindowPreview? = null
    private var windowShown: SolidColorPick.Shown? = null

    // The Settings window redrawn for what the sheet now shows.
    private val showWindow = { shown: SolidColorPick.Shown? ->
        windowShown = shown
        window?.refresh()
    }

    // onDismiss: after the last colour is saved.
    fun show(onDismiss: () -> Unit = {}) {
        val current = pick.current
        TitleFit.watch(binding.styleTitle)
        binding.styleTitle.setText(pick.title)
        listOf(binding.slotGroup, binding.contrastRow, binding.styleDefault).forEach { it.visibility = View.GONE }
        binding.stripSurface.background = SurfaceShapes.background(
            context.getColor(R.color.raised), null, context.dp(STRIP_RADIUS_DP).toFloat()
        )
        binding.stripAccent.background = dot
        renderStrip(current)
        addFollowRow()
        pick.windowPrefs?.let { prefsFor ->
            window = SettingsWindowPreview.over(binding.stripSurface) { prefsFor(windowShown) }
        }
        if (pick.revert == null) binding.styleRevert.visibility = View.GONE
        binding.styleRevert.setOnClickListener {
            pick.revert?.let { back ->
                pending = null
                back()
                renderStrip(pick.current)
                panel.show(pick.current or OPAQUE, FULL)
                showFollowing(pick.follow?.on == true)
                showWindow(null)
                binding.styleRevert.visibility = View.INVISIBLE
            }
        }
        panel.show(current or OPAQUE, FULL)
        dialog.setContentView(binding.root)
        StyleStage.paintSheet(context, dialog, prefs)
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
        showWindow(SolidColorPick.Shown(color = rgb))
        if (live) {
            pending = rgb
        } else {
            pending = null
            pick.onColor(rgb)
            changed()
        }
        showFollowing(false)
    }

    override fun onPreset(key: String) {
        pending = null
        presetColors[key]?.let(::renderStrip)
        showWindow(SolidColorPick.Shown(preset = key))
        pick.onPreset(key)
        showFollowing(false)
        changed()
    }

    // Nebula (E3): Revert shows once something was picked.
    private val changed = {
        if (pick.revert != null) binding.styleRevert.visibility = View.VISIBLE
    }

    // The follow switch under the title, over the sample.
    private fun addFollowRow() {
        val follow = pick.follow ?: return
        val switch = followSwitch ?: return
        val label = TextView(context).apply {
            setText(follow.label)
            setTextColor(context.getColor(R.color.textPrimary))
            textSizeOf(R.dimen.text_body)
        }
        switch.contentDescription = context.getString(follow.label)
        val row = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(label, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(switch)
            setOnClickListener { switch.toggle() }
        }
        val column = binding.stripSurface.parent as ViewGroup
        column.addView(
            row, column.indexOfChild(binding.stripSurface),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.dp(ROW_DP))
                .apply { topMargin = context.dp(ROW_TOP_DP) }
        )
        showFollowing(follow.on)
    }

    // Shows the switch on or off without acting on it.
    private fun showFollowing(on: Boolean) {
        val switch = followSwitch ?: return
        switch.setOnCheckedChangeListener(null)
        switch.isChecked = on
        switch.setOnCheckedChangeListener { _, checked -> followChanged(checked) }
    }

    // On: the setting follows, and the picker shows that colour. Off: the
    // colour it showed is kept as the setting's own.
    private fun followChanged(on: Boolean) {
        val follow = pick.follow ?: return
        pending = null
        if (on) {
            follow.follow()
            renderStrip(follow.color)
            panel.show(follow.color or OPAQUE, FULL)
            showWindow(SolidColorPick.Shown(following = true))
        } else {
            pick.onColor(shown or OPAQUE)
            showWindow(SolidColorPick.Shown(color = shown))
        }
        changed()
    }

    override fun onOpacity(percent: Int, live: Boolean) = Unit

    override fun onDone() = dialog.dismiss()

    private fun colorOf(spec: ColorSpec): Int? = when {
        spec.fixed != null -> HexColor.parse(spec.fixed)?.or(OPAQUE)
        spec.role != null && spec.tone != null -> palette.tone(spec.role, spec.tone) or OPAQUE
        else -> null
    }

    private fun renderStrip(color: Int) {
        shown = color
        binding.stripText.setTextColor(color or OPAQUE)
        dot.setColor(color or OPAQUE)
    }

    private companion object {
        const val OPAQUE = 0xFF000000.toInt()
        const val FULL = 100
        const val STRIP_RADIUS_DP = 14
        const val ROW_DP = 48
        const val ROW_TOP_DP = 8
    }
}

// What SettingsCatalogue.Actions.pickSolidColor shows: the title, the
// colour now, named presets (by key) and the writes.
class SolidColorPick(
    @StringRes val title: Int,
    val current: Int,
    val presets: Presets? = null,
    val onPreset: (String) -> Unit = {},
    val follow: FollowOption? = null,
    val onColor: (Int) -> Unit
) {
    // Nebula (E3): puts the setting back as the sheet opened on it; null
    // for no Revert button.
    var revert: (() -> Unit)? = null

    // Nebula: a Settings window in place of the sample, drawn with the prefs
    // what is shown would give (null: as stored); null for the sample.
    var windowPrefs: ((Shown?) -> LauncherPrefs)? = null

    // What the sheet shows: a preset, the followed colour, or a colour.
    class Shown(val preset: String? = null, val following: Boolean = false, val color: Int = 0)
}

// A colour that can follow something else (the accent, the system's):
// the switch's label, the colour it follows now, whether it follows, and
// the write that makes it.
class FollowOption(
    @StringRes val label: Int,
    val color: Int,
    val on: Boolean,
    val follow: () -> Unit
)
