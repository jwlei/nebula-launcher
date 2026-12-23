package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeList
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.ui.LabelFont

// Nebula: the List's own font (C3): the labels' font, or any font, Custom
// always among them. Its reset goes back to the labels' font.
internal class ListFontRow(
    private val prefs: () -> LauncherPrefs,
    private val pickChoice: (Choice) -> Unit,
    // null: the labels' font.
    private val label: (LabelFont?) -> String,
    // Runs set now, or once Custom has its file (CustomFont.pick).
    private val pick: (chosen: LabelFont?, current: LabelFont?, set: () -> Unit) -> Unit,
    private val edit: (HomeList.() -> HomeList) -> Unit
) {

    private val fonts = listOf<LabelFont?>(null) + CustomFont.offered

    fun row(): SettingItem = SettingItem.Row(
        R.string.label_font,
        subtitle = { label(current(it)) },
        onClick = {
            val now = current(prefs())
            pickChoice(
                Choice(R.string.label_font, fonts.map(label), fonts.indexOf(now), onPick = { index ->
                    val font = fonts[index]
                    pick(font, now) { edit { copy(font = font?.name.orEmpty()) } }
                })
            )
        }
    ).resettable(RowReset.of({ HomeScreens.list(it).font }) { stored -> edit { copy(font = stored) } })

    private fun current(prefs: LauncherPrefs): LabelFont? =
        HomeScreens.list(prefs).font.takeIf { it.isNotEmpty() }?.let(LabelFont::fromName)
}
