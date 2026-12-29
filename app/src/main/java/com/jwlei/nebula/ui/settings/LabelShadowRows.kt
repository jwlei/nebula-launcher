package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelShadow
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: Label shadow, a switch with the shadow's colour and strength, as a
// surface's own shadow has them (ShadowRows). The default is on Icons and
// labels, where the two always show: clocks and the List style take them too,
// switch or not. The home screen, dock, drawer, folders and Search by index
// have theirs on their own page, among Custom labels, folded under the switch.
internal class LabelShadowRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows
) {

    // One place's shadow: what it is, how it is changed, and the settings with it.
    private class Place(
        val of: (LauncherPrefs) -> ShadowPick,
        val edit: (ShadowPick.() -> ShadowPick) -> Unit,
        val with: (LauncherPrefs, ShadowPick) -> LauncherPrefs
    )

    fun default(): List<SettingItem> {
        val place = Place(ShadowPick::shared, ::editShared) { prefs, shadow ->
            prefs.withLabels {
                copy(labelShadow = shadow.on, labelShadowColor = shadow.color, labelShadowStrength = shadow.strength)
            }
        }
        return listOf(
            // Which pages it leaves out, once one has labels of its own.
            switch(place) { ownLabelsNote(context, it) ?: context.getString(R.string.label_shadow_default_summary) }
                .apply { describedBy(R.string.label_shadow_default_summary) },
            color(place).nested(),
            strength(place, min = 0, note = R.string.text_shadow_note).nested()
        )
    }

    // Only what changed, so of two quick changes neither takes the other back.
    private fun editShared(change: ShadowPick.() -> ShadowPick) {
        val now = ShadowPick.shared(viewModel.state.value.prefs)
        val then = now.change()
        viewModel.setAll(
            listOfNotNull(
                PrefWrite(Pref.labelShadow, then.on).takeIf { then.on != now.on },
                PrefWrite(Pref.labelShadowColor, then.color).takeIf { then.color != now.color },
                PrefWrite(Pref.labelShadowStrength, then.strength).takeIf { then.strength != now.strength }
            )
        )
    }

    fun own(at: LabelContext): List<SettingItem> {
        val place = Place(
            of = { ShadowPick.of(LabelConfig.decode(it.labels.labelConfig).stored(at), it) },
            edit = { change ->
                val prefs = viewModel.state.value.prefs
                viewModel.updateLabelOverride(at) { it.wearing(ShadowPick.of(it, prefs).change()) }
            },
            with = { prefs, shadow ->
                val config = LabelConfig.decode(prefs.labels.labelConfig)
                prefs.withLabels { copy(labelConfig = config.with(at, config.stored(at).wearing(shadow)).encode()) }
            }
        )
        val off: (LauncherPrefs) -> SettingItem.HiddenBy? = { needsOn(R.string.label_shadow, !place.of(it).shown) }
        // From 1: none at all is the switch's to say here.
        val under = listOf(color(place), strength(place, min = 1))
        return listOf(switch(place)) + under.map { it.hiddenWhen(off).nested() }
    }

    private fun switch(
        place: Place, subtitle: ((LauncherPrefs) -> CharSequence?)? = null
    ): SettingItem = SettingItem.Toggle(
        R.string.label_shadow,
        subtitleText = subtitle,
        get = { place.of(it).shown },
        set = { on -> place.edit { switched(on) } }
    )

    private fun color(place: Place): SettingItem =
        rows.color(R.string.label_shadow_color, { place.of(it).color }) { place.edit { copy(color = it) } }

    private fun strength(place: Place, min: Int, note: Int = 0): SettingItem = SettingItem.Slider(
        R.string.text_shadow_strength,
        min = min, max = LabelShadow.MAX_STRENGTH,
        get = { place.of(it).strength },
        set = { place.edit { copy(strength = it) } },
        display = { context.getString(R.string.opacity_percent, it) },
        preview = { prefs, v -> place.with(prefs, place.of(prefs).copy(strength = v)) },
        note = { if (note == 0) null else context.getString(note) }
    ).resettable(RowReset.of({ place.of(it).strength }) { place.edit { strengthReset(it) } })
}
