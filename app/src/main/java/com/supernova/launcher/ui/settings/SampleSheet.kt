package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.Color
import android.text.TextUtils
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.databinding.SheetSamplesBinding
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.dp

// Nebula: looks to pick from, each drawn as it would be, in a card on a
// sheet in the settings colours, as the app and widget pickers are
// (PickerLook). A tap picks and closes.
class SampleSheet(private val look: PickerLook, private val columns: Int, private val sampleHeightDp: Int) {

    // onHold: what a long press does, for a sample with more to it than a pick.
    class Sample(
        val name: String,
        val view: View,
        val chosen: Boolean = false,
        val onHold: (() -> Unit)? = null,
        val onPick: () -> Unit
    )

    private val context: Context = look.context

    fun show(title: String, about: String, samples: List<Sample>) {
        val binding = SheetSamplesBinding.inflate(LayoutInflater.from(context))
        val sheet = Sheets.open(context)
        binding.samplesTitle.text = title
        binding.samplesAbout.text = about
        // Why a blur may show as a plain tint here.
        binding.samplesBlurNote.isVisible = !SupernovaAccessibilityService.isEnabled(context)
        binding.samplesTitle.setTextColor(look.ink)
        listOf(binding.samplesAbout, binding.samplesBlurNote).forEach { it.setTextColor(look.muted) }
        binding.samplesGrid.background = look.plate(look.card, CARD_RADIUS_DP)
        samples.chunked(columns).forEach { tiles ->
            val row = LinearLayout(context)
            repeat(columns) { column ->
                val tile = tiles.getOrNull(column)?.let { sample ->
                    tile(sample, onHeld = sheet::dismiss) {
                        sheet.dismiss()
                        sample.onPick()
                    }
                } ?: Space(context)
                row.addView(tile, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            binding.samplesGrid.addView(row)
        }
        sheet.setContentView(binding.root)
        look.sheet(sheet)
        sheet.show()
    }

    private fun tile(sample: Sample, onHeld: () -> Unit, onClick: () -> Unit): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val pad = context.dp(PAD_DP)
        setPadding(pad, pad, pad, pad)
        background = look.plate(if (sample.chosen) look.tinted else Color.TRANSPARENT, RADIUS_DP).also { plate ->
            if (sample.chosen) plate.setStroke(context.dp(RING_DP), look.accent)
        }
        addView(sample.view, LinearLayout.LayoutParams(MATCH, context.dp(sampleHeightDp)))
        addView(label(sample.name), LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = pad })
        isSelected = sample.chosen
        contentDescription =
            if (sample.chosen) context.getString(R.string.onboarding_selected, sample.name) else sample.name
        setOnClickListener { onClick() }
    }.also { tile ->
        sample.onHold?.let { hold ->
            tile.setOnLongClickListener {
                onHeld()
                hold()
                true
            }
        }
    }

    private fun label(name: String) = TextView(context).apply {
        text = name
        textSize = NAME_SP
        gravity = Gravity.CENTER_HORIZONTAL
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        setTextColor(look.ink)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        const val CARD_RADIUS_DP = 20
        const val PAD_DP = 6
        const val RADIUS_DP = 18
        const val RING_DP = 2
        const val NAME_SP = 13f
    }
}
