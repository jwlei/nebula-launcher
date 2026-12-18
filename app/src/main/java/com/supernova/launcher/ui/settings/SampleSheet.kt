package com.supernova.launcher.ui.settings

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.text.TextUtils
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.databinding.SheetSampleCarouselBinding
import com.supernova.launcher.databinding.SheetSamplesBinding
import com.supernova.launcher.ui.AppTraySheet
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.dp

// Nebula: looks to pick from, each drawn as it would be, in a card on a
// sheet in the settings colours, as the app and widget pickers are
// (PickerLook). A tap picks and closes. showCarousel lays them out a page
// tall instead, one large sample at a time; columns and sample height are
// the grid's only.
class SampleSheet(private val look: PickerLook, private val columns: Int = 1, private val sampleHeightDp: Int = 0) {

    // onHold: what a long press does, for a sample with more to it than a
    // pick. direct: a tile that is an action, not a look (My themes' Save),
    // which a tap runs even where the carousel's button takes the looks.
    class Sample(
        val name: String,
        val view: View,
        val chosen: Boolean = false,
        val onHold: (() -> Unit)? = null,
        val direct: Boolean = false,
        val onPick: () -> Unit
    )

    // A button under the carousel that takes the sample tapped (SamplePick),
    // in place of a tap picking: for a look that replaces the user's own,
    // whose onApply asks first. close shuts the sheet.
    class Apply(val label: String, val onApply: (index: Int, close: () -> Unit) -> Unit)

    private val context: Context = look.context

    // fullPage: the whole screen tall, with a back arrow (Sheets.fullPage).
    fun show(title: String, about: String, samples: List<Sample>, fullPage: Boolean = false) {
        val binding = SheetSamplesBinding.inflate(LayoutInflater.from(context))
        val sheet = Sheets.open(context)
        binding.samplesTitle.text = title
        binding.samplesAbout.text = about
        // Why a blur may show as a plain tint here.
        blurNote(binding.samplesBlurNote)
        binding.samplesTitle.setTextColor(look.ink)
        listOf(binding.samplesAbout, binding.samplesBlurNote).forEach { it.setTextColor(look.muted) }
        binding.samplesGrid.background = look.plate(look.card, CARD_RADIUS_DP)
        samples.chunked(columns).forEach { tiles ->
            val row = LinearLayout(context)
            repeat(columns) { column ->
                val tile = tiles.getOrNull(column)?.let { sample ->
                    tile(sample, sampleHeight(), onHeld = sheet::dismiss) {
                        sheet.dismiss()
                        sample.onPick()
                    }
                } ?: Space(context)
                row.addView(tile, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            binding.samplesGrid.addView(row)
        }
        sheet.setContentView(binding.root)
        if (fullPage) {
            binding.sheetBack.imageTintList = ColorStateList.valueOf(look.ink)
            Sheets.fullPage(sheet)
        }
        look.sheet(sheet)
        sheet.show()
    }

    // Nebula: the same samples a whole page tall, each as large as the page
    // allows, swiped through one at a time and opened on the one chosen. With
    // apply, a tap picks a sample and brings it to the middle, and the button,
    // grey until then, takes it.
    fun showCarousel(title: String, about: String, samples: List<Sample>, apply: Apply? = null) {
        val binding = SheetSampleCarouselBinding.inflate(LayoutInflater.from(context))
        val sheet = Sheets.open(context)
        binding.carouselTitle.text = title
        binding.carouselAbout.text = about
        blurNote(binding.carouselBlurNote)
        binding.carouselTitle.setTextColor(look.ink)
        binding.sheetBack.imageTintList = ColorStateList.valueOf(look.ink)
        listOf(binding.carouselAbout, binding.carouselBlurNote).forEach { it.setTextColor(look.muted) }
        val list = binding.carouselList
        val pick = SamplePick()
        lateinit var tiles: List<View>
        val refresh = { showPick(binding.carouselApply, samples.zip(tiles), pick) }
        tiles = samples.mapIndexed { index, sample ->
            // The preview takes what the label leaves of the page's height.
            val preview = LinearLayout.LayoutParams(MATCH, 0, 1f)
            tile(sample, preview, onHeld = sheet::dismiss, inUse = sample.chosen) {
                if (apply != null && !sample.direct) {
                    pick.tap(index)
                    SampleCarousel.centre(list, index)
                    refresh()
                } else {
                    sheet.dismiss()
                    sample.onPick()
                }
            }
        }
        SampleCarousel.attach(list, tiles, samples.indexOfFirst { it.chosen })
        binding.carouselApply.isVisible = apply != null
        apply?.let { action ->
            binding.carouselApply.text = action.label
            binding.carouselApply.background = look.plate(look.accent, APPLY_RADIUS_DP)
            binding.carouselApply.setTextColor(look.onAccent)
            binding.carouselApply.setOnClickListener {
                pick.taken(SampleCarousel.centred(list))?.let { action.onApply(it, sheet::dismiss) }
            }
            SampleCarousel.onSettled(list) { centred ->
                val rested = samples.getOrNull(centred)
                if (pick.settled(centred, takes = rested != null && !rested.chosen && !rested.direct)) refresh()
            }
            refresh()
        }
        sheet.setContentView(binding.root)
        look.sheet(sheet)
        Sheets.fullPage(sheet)
        AppTraySheet.fillBars(sheet, look)
        sheet.show()
    }

    // Why a blur may show as a plain tint here: the service is off, or
    // (Nebula) the phone is too old for Nebula to blur at all, which the
    // note then says in place of pointing at a service that would not help.
    private fun blurNote(note: TextView) {
        val can = com.supernova.launcher.ui.backdrop.Backdrop.supported()
        if (!can) note.setText(R.string.presets_no_blur_note)
        note.isVisible = !can || !SupernovaAccessibilityService.isEnabled(context)
    }

    // The button dim and dead until a sample is picked, and that sample ringed.
    private fun showPick(button: View, tiles: List<Pair<Sample, View>>, pick: SamplePick) {
        button.isEnabled = pick.made
        button.alpha = if (pick.made) 1f else APPLY_WAITING_ALPHA
        tiles.forEachIndexed { index, (sample, tile) -> tile.background = plate(sample, ring = index == pick.index) }
    }

    // A tile's plate: tinted for the look in use, ringed for the one a tap
    // takes. In the grid those are one, a tap there picking and closing; in
    // the carousel the ring is the pick's alone, and the look in use says so
    // under its name (tile's inUse), so the two are told apart.
    private fun plate(sample: Sample, ring: Boolean) =
        look.plate(if (sample.chosen) look.tinted else Color.TRANSPARENT, RADIUS_DP).also { plate ->
            if (ring) plate.setStroke(context.dp(RING_DP), look.accent)
        }

    private fun sampleHeight() = LinearLayout.LayoutParams(MATCH, context.dp(sampleHeightDp))

    // inUse: a carousel's tile, and whether its look is the one in use;
    // null in the grid.
    private fun tile(
        sample: Sample,
        preview: LinearLayout.LayoutParams,
        onHeld: () -> Unit,
        inUse: Boolean? = null,
        onClick: () -> Unit
    ): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val pad = context.dp(PAD_DP)
        setPadding(pad, pad, pad, pad)
        background = plate(sample, ring = inUse == null && sample.chosen)
        addView(sample.view, preview)
        val labelSp = if (inUse == null) NAME_SP else CAROUSEL_NAME_SP
        addView(label(sample.name, labelSp), LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = pad })
        // On every tile, shown or not, so the samples stay one size.
        inUse?.let { addView(inUseNote(shown = it), LinearLayout.LayoutParams(MATCH, WRAP)) }
        isSelected = sample.chosen
        val state = if (inUse == null) R.string.onboarding_selected else R.string.sample_in_use_named
        contentDescription = if (sample.chosen) context.getString(state, sample.name) else sample.name
        setOnClickListener { onClick() }
    }.also { tile ->
        sample.onHold?.let { hold ->
            tile.setOnLongClickListener {
                // Here, while the tile is on screen: the framework's own buzz
                // comes after this returns, when onHeld has closed the sheet
                // and taken the tile off the window, and a detached view
                // gives none.
                tile.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                onHeld()
                hold()
                true
            }
        }
    }

    private fun inUseNote(shown: Boolean) = TextView(context).apply {
        setText(R.string.sample_in_use)
        textSize = IN_USE_SP
        gravity = Gravity.CENTER_HORIZONTAL
        setTextColor(look.accent)
        visibility = if (shown) View.VISIBLE else View.INVISIBLE
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun label(name: String, sp: Float) = TextView(context).apply {
        text = name
        textSize = sp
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
        const val CAROUSEL_NAME_SP = 16f
        const val APPLY_RADIUS_DP = 26
        const val APPLY_WAITING_ALPHA = 0.38f
        const val IN_USE_SP = 13f
    }
}
