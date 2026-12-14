package com.supernova.launcher.ui.settings

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.databinding.SheetPresetsBinding
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.PresetSampleView
import kotlin.math.roundToInt

// Nebula: the presets, each drawn as it would look (PresetSampleView), the
// one worn now ringed. A tap wears it and closes the sheet, onto the Theme
// page where every part of it can be changed.
class PresetSheet(
    private val activity: Activity,
    private val prefs: LauncherPrefs,
    private val accent: Int,
    private val onPick: (ColorPreset) -> Unit
) {

    fun show() {
        val binding = SheetPresetsBinding.inflate(activity.layoutInflater)
        val sheet = Sheets.open(activity)
        binding.presetsBlurNote.isVisible = !SupernovaAccessibilityService.isEnabled(activity)
        val current = ColorPresets.of(prefs)
        ColorPreset.entries.chunked(COLUMNS).forEach { presets ->
            val row = LinearLayout(activity)
            for (column in 0 until COLUMNS) {
                val tile = presets.getOrNull(column)?.let { preset ->
                    tile(preset, chosen = preset == current) {
                        sheet.dismiss()
                        onPick(preset)
                    }
                } ?: Space(activity)
                row.addView(tile, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            binding.presetsGrid.addView(row)
        }
        sheet.setContentView(binding.root)
        sheet.show()
    }

    private fun tile(preset: ColorPreset, chosen: Boolean, onClick: () -> Unit): View {
        val name = activity.getString(preset.label)
        val label = TextView(activity).apply {
            text = name
            textSize = NAME_SP
            gravity = Gravity.CENTER_HORIZONTAL
            setTextColor(activity.getColor(R.color.textPrimary))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        return LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(PAD_DP)
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                cornerRadius = dp(RADIUS_DP).toFloat()
                if (chosen) setStroke(dp(RING_DP), accent)
            }
            addView(
                PresetSampleView(activity, prefs, preset),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(SAMPLE_HEIGHT_DP))
            )
            addView(
                label,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { topMargin = pad }
            )
            isSelected = chosen
            contentDescription = if (chosen) activity.getString(R.string.onboarding_selected, name) else name
            setOnClickListener { onClick() }
        }
    }

    private fun dp(value: Int): Int = (value * activity.resources.displayMetrics.density).roundToInt()

    private companion object {
        const val COLUMNS = 3
        const val PAD_DP = 6
        const val RADIUS_DP = 18
        const val RING_DP = 2
        const val SAMPLE_HEIGHT_DP = 150
        const val NAME_SP = 13f
    }
}
