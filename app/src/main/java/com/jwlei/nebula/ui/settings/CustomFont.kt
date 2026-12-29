package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PartWrite
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelFont
import com.jwlei.nebula.ui.OwnFont

// Nebula (C3): the labels' own font file as the font pickers' "Custom",
// offered in every one of them whether or not there is a file yet. With no
// file, picking it opens the file picker, and it is set once the file reads
// as a font. With a file it reads "Custom · <file>", and picking it again
// offers another file or none. Removing the file puts every place that had
// Custom back on the default font. The file is not in backups (OwnFont).
internal object CustomFont {

    // Every font, Custom last.
    val offered: List<LabelFont> get() = LabelFont.entries

    fun label(context: Context, font: LabelFont): String =
        if (font == LabelFont.OWN) {
            OwnFont.name?.let { context.getString(R.string.font_custom_named, it) }
                ?: context.getString(R.string.font_custom)
        } else {
            context.getString(EnumLabels.of(font))
        }

    // current: the font in force. set runs now, or once Custom has its file.
    fun pick(
        context: Context,
        actions: SettingsCatalogue.Actions,
        chosen: LabelFont?,
        current: LabelFont?,
        set: () -> Unit
    ) {
        when {
            chosen != LabelFont.OWN -> set()
            !OwnFont.isSet -> actions.changeFontFile(false, set)
            current == LabelFont.OWN -> offerFile(context, actions)
            else -> set()
        }
    }

    // Custom picked while it is in force: another file, or none.
    private fun offerFile(context: Context, actions: SettingsCatalogue.Actions) {
        val labels = listOf(R.string.font_file_replace, R.string.font_file_remove).map(context::getString)
        actions.pickChoice(
            Choice(R.string.font_custom, labels, selected = -1, onPick = { actions.changeFontFile(it == 1) {} })
        )
    }

    // The settings with every Custom back on the default font: the labels',
    // each surface's own labels, the A-Z list's.
    fun withoutOwn(prefs: LauncherPrefs): LauncherPrefs {
        val own = LabelFont.OWN.name
        val labels = LabelConfig.decode(prefs.labels.labelConfig)
        val cleared = labels.withoutOwn()
        val screens = HomeScreens.decode(prefs.home.homeScreens)
        val list = screens.list.takeIf { it.font.equals(own, ignoreCase = true) }?.copy(font = "") ?: screens.list
        return prefs
            .withLabels {
                copy(
                    labelFont = if (prefs.labels.labelFont == LabelFont.OWN) {
                        LabelFont.DEFAULT
                    } else {
                        prefs.labels.labelFont
                    },
                    labelConfig = if (cleared == labels) prefs.labels.labelConfig else cleared.encode()
                )
            }
            .withHome {
                copy(
                    homeScreens = if (list == screens.list) {
                        prefs.home.homeScreens
                    } else {
                        screens.copy(list = list).encode()
                    }
                )
            }
    }

    private fun LabelConfig.withoutOwn(): LabelConfig = LabelContext.entries.fold(this) { config, context ->
        val stored = config.stored(context)
        val own = stored.font.equals(LabelFont.OWN.name, ignoreCase = true)
        if (own) config.with(context, stored.copy(font = null)) else config
    }

    fun resetWrites(prefs: LauncherPrefs): List<PrefWrite<*>> {
        val reset = withoutOwn(prefs)
        return listOfNotNull(
            PrefWrite(Pref.labelFont, reset.labels.labelFont).takeIf {
                reset.labels.labelFont != prefs.labels.labelFont
            },
            PartWrite.labels(prefs) { withoutOwn() }.takeIf { reset.labels.labelConfig != prefs.labels.labelConfig },
            PrefWrite(Pref.homeScreens, reset.home.homeScreens).takeIf {
                reset.home.homeScreens != prefs.home.homeScreens
            }
        )
    }
}
