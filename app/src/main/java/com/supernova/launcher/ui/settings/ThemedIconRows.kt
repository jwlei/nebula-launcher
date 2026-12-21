package com.supernova.launcher.ui.settings

import android.content.Context
import android.os.Build
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.ThemedIconLook
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.AccentTheme
import com.supernova.launcher.ui.theme.HexColor

// Nebula: the rows under Themed icons that set how the themed icons look
// (ThemedIconLook): where their colours come from, and whether the glyph
// sits on a plate. Both edit the one JSON in Pref.themedIconLook, each
// starting from the prefs as they are at the write, so neither puts back
// what the other changed. Like the switch over them they exist on Android
// 13+ only, and leave the page while Themed icons is off.
internal object ThemedIconRows {

    private val SOURCES = ThemedIconLook.Source.entries

    // System monochrome layers exist only on Android 13+, as on the switch.
    private val hasThemedIcons: (LauncherPrefs) -> Boolean =
        { Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU }

    // Under the switch, and gone with it. Found by the switch's name too:
    // "Colors from" and "Plate" alone don't say what they are of.
    private fun SettingItem.underThemedIcons(): SettingItem =
        hiddenWhen { needsOn(R.string.themed_icons, !it.themedIcons) }.nested().searchableBy(R.string.themed_icons)

    // The source's name, with the picked colour's dot while it is One color.
    fun colors(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions): SettingItem =
        SettingItem.Row(
            R.string.widget_look_colors_from,
            subtitle = { context.getString(EnumLabels.of(ThemedIconLook.of(it).source)) },
            onClick = {
                val now = ThemedIconLook.of(viewModel.state.value.prefs).source
                val labels = SOURCES.map { context.getString(EnumLabels.of(it)) }
                actions.pickChoice(
                    Choice(R.string.widget_look_colors_from, labels, SOURCES.indexOf(now), { which ->
                        pickSource(context, viewModel, actions, SOURCES[which])
                    })
                )
            },
            visibleIf = hasThemedIcons,
            look = SettingItem.RowLook(swatch = ::ownColor)
        ).resettable(
            RowReset({ a, b -> colorsOf(a) != colorsOf(b) }) { target ->
                val (source, seed) = colorsOf(target)
                edit(viewModel) { it.copy(source = source, seed = seed ?: it.seed) }
            }
        ).underThemedIcons()

    fun plate(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.themed_icon_plate,
        get = { ThemedIconLook.of(it).plate },
        set = { on -> edit(viewModel) { it.copy(plate = on) } },
        visibleIf = hasThemedIcons,
        subtitle = R.string.themed_icon_plate_summary
    ).underThemedIcons()

    // One color goes on with a colour of its own at once: the one picked
    // before, else the launcher's accent, which the picker then opens on.
    // Stored straight away, so the icons wear what the picker shows even if
    // it is closed without a pick (an empty seed would be the palette's
    // fallback blue).
    private fun pickSource(
        context: Context,
        viewModel: LauncherViewModel,
        actions: SettingsCatalogue.Actions,
        source: ThemedIconLook.Source
    ) {
        val prefs = viewModel.state.value.prefs
        if (source != ThemedIconLook.Source.OWN) {
            edit(viewModel) { it.copy(source = source) }
            return
        }
        val seed = ThemedIconLook.of(prefs).seed.ifBlank { hex(AccentTheme.color(context, prefs)) }
        edit(viewModel) { it.copy(source = source, seed = seed) }
        pickSeed(context, viewModel, actions, seed)
    }

    // One color's colour in the colour picker, as the palette's own colour
    // is picked (SettingsActivity.promptPaletteSeed). A pick writes One
    // color with it, so it holds even if the choice before it has not been
    // stored yet.
    private fun pickSeed(
        context: Context,
        viewModel: LauncherViewModel,
        actions: SettingsCatalogue.Actions,
        openedOn: String
    ) {
        val current = HexColor.parse(openedOn) ?: AccentTheme.color(context, viewModel.state.value.prefs)
        actions.pickSolidColor(
            SolidColorPick(R.string.themed_icon_color, current, onColor = { color ->
                edit(viewModel) { it.copy(source = ThemedIconLook.Source.OWN, seed = hex(color)) }
            }).apply {
                // Back to the colour the sheet opened on.
                revert = { edit(viewModel) { it.copy(seed = openedOn) } }
            }
        )
    }

    // The look as stored now, changed and written back whole.
    private fun edit(viewModel: LauncherViewModel, change: (ThemedIconLook) -> ThemedIconLook) {
        val look = change(ThemedIconLook.of(viewModel.state.value.prefs))
        viewModel.set(Pref.themedIconLook, look.encode())
    }

    // What the Colors from row shows and resets: the source, and One color's
    // colour while it is the source. A colour kept from an earlier One color
    // under another source is left as it is, ready for One color again.
    private fun colorsOf(prefs: LauncherPrefs): Pair<ThemedIconLook.Source, String?> =
        ThemedIconLook.of(prefs).let { look ->
            look.source to look.seed.takeIf { look.source == ThemedIconLook.Source.OWN }
        }

    private fun ownColor(prefs: LauncherPrefs): Int? =
        ThemedIconLook.of(prefs).takeIf { it.source == ThemedIconLook.Source.OWN }?.let { HexColor.parse(it.seed) }

    private fun hex(color: Int): String = HexColor.format(color, withAlpha = false)
}
