package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.LabelConfig
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelOverride
import com.supernova.launcher.ui.LabelShadow
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: Label shadow, a switch with the shadow's colour and strength folded
// under it while it is on, as a surface's own shadow has them (ShadowRows). The
// default is on Icons and labels; the home screen, dock, drawer, folders and
// Search by index have theirs on their own page, among Custom labels.
internal class LabelShadowRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows
) {

    private data class Shadow(val on: Boolean, val color: String, val strength: Int)

    // One place's shadow: what it is, how it is saved, and the settings with it.
    private class Place(
        val of: (LauncherPrefs) -> Shadow,
        val save: (Shadow) -> Unit,
        val with: (LauncherPrefs, Shadow) -> LauncherPrefs
    )

    fun default(): List<SettingItem> = rows(
        Place(
            of = ::shared,
            save = {
                viewModel.setAll(
                    listOf(
                        PrefWrite(Pref.labelShadow, it.on),
                        PrefWrite(Pref.labelShadowColor, it.color),
                        PrefWrite(Pref.labelShadowStrength, it.strength)
                    )
                )
            },
            with = { prefs, shadow ->
                prefs.copy(
                    labelShadow = shadow.on, labelShadowColor = shadow.color, labelShadowStrength = shadow.strength
                )
            }
        ),
        subtitle = R.string.label_shadow_default_summary,
        strengthNote = R.string.text_shadow_note
    )

    fun own(place: LabelContext): List<SettingItem> {
        fun LabelOverride.wearing(shadow: Shadow) =
            copy(shadow = shadow.on, shadowColor = shadow.color, shadowStrength = shadow.strength)
        return rows(
            Place(
                of = { prefs ->
                    val own = LabelConfig.decode(prefs.labelConfig).stored(place)
                    val shared = shared(prefs)
                    Shadow(
                        own.shadow ?: shared.on, own.shadowColor ?: shared.color, own.shadowStrength ?: shared.strength
                    )
                },
                save = { shadow -> viewModel.updateLabelOverride(place) { it.wearing(shadow) } },
                with = { prefs, shadow ->
                    val config = LabelConfig.decode(prefs.labelConfig)
                    prefs.copy(labelConfig = config.with(place, config.stored(place).wearing(shadow)).encode())
                }
            )
        )
    }

    private fun shared(prefs: LauncherPrefs) =
        Shadow(prefs.labelShadow, prefs.labelShadowColor, prefs.labelShadowStrength)

    private fun rows(place: Place, subtitle: Int = 0, strengthNote: Int = 0): List<SettingItem> {
        val off: (LauncherPrefs) -> SettingItem.HiddenBy? = { needsOn(R.string.label_shadow, !place.of(it).on) }
        fun edit(change: Shadow.() -> Shadow) = place.save(place.of(viewModel.state.value.prefs).change())
        return listOf(
            SettingItem.Toggle(
                R.string.label_shadow,
                subtitle = subtitle,
                get = { place.of(it).on },
                set = { on -> edit { copy(on = on) } }
            ),
            rows.color(R.string.label_shadow_color, { place.of(it).color }) { edit { copy(color = it) } }
                .hiddenWhen(off).nested(),
            SettingItem.Slider(
                R.string.text_shadow_strength,
                // From 1: none at all is the switch's to say.
                min = 1, max = LabelShadow.MAX_STRENGTH,
                get = { place.of(it).strength },
                set = { edit { copy(strength = it) } },
                display = { context.getString(R.string.opacity_percent, it) },
                preview = { prefs, v -> place.with(prefs, place.of(prefs).copy(strength = v)) },
                note = { if (strengthNote == 0) null else context.getString(strengthNote) }
            ).hiddenWhen(off).nested()
        )
    }
}
