package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.settings.StylePickerSheet.OwnStyle.Slots
import com.supernova.launcher.ui.theme.MaterialOverrides
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceStyle
import com.supernova.launcher.widget.LookColors
import com.supernova.launcher.widget.LookText
import com.supernova.launcher.widget.own.BuiltInPanel

// Nebula: one widget's colours in the Style sheet every surface uses, from
// its page's Colors and background (WidgetLookRows): its background, and
// what its text colour goes on (LookText), each pick put on its look
// (LookColors) as it is made.
internal class WidgetColorSheet(private val held: HeldWidget) {

    fun open() {
        val context = held.context
        val opened = LookColors.style(edited(), LookColors.FIRST_TINT.takeIf { held.words == LookText.TINT })
        val restore = panelBack()
        // Each save takes what moved since the last one, so a colour moved
        // back is put back too.
        var last = opened
        fun put(picked: SurfaceStyle, live: Boolean) {
            val next = LookColors.picked(held.look(), edited(), last, picked, drawn(picked))
            if (live) held.live { held.write(next) } else held.write(next)
            last = picked
            restore()
        }
        StylePickerSheet.show(
            context, held.viewModel, SurfaceId.WIDGETS,
            edited = StylePickerSheet.OwnStyle(
                held.name() ?: context.getString(R.string.widget), opened, slots(),
                // Nebula: this widget in the sheet's preview, as its page's
                // preview draws it; its sample, where it can't be shown,
                // wears the picks.
                preview = StylePickerSheet.ItemPreview(
                    shown = { prefs, picked -> held.shown(picked?.let { styled(prefs, it) } ?: prefs) },
                    widget = held.shownWidget()
                ),
                // A colour, an opacity or a blur still under the finger.
                shown = { picked -> put(picked, live = true) }
            ) { picked -> put(picked, live = false) }
        )
    }

    // After each pick: back to the background the sheet opened on (Revert),
    // the built-in panel that stood over it, which the picks between turned
    // off (HeldWidget.write), is back too.
    private fun panelBack(): () -> Unit {
        fun on() = BuiltInPanel.shown(held.context, held.own, held.id)
        val before = held.worn()
        val had = on()
        return {
            if (had && !on() && BuiltInPanel.sameBackground(before, held.worn())) {
                BuiltInPanel.show(held.context, held.own, held.id, on = true)
                held.refresh()
            }
        }
    }

    private fun edited() = LookColors.edited(held.look(), held.worn(), held.words)

    // A Clock's text is as see-through as its page's Text opacity says.
    private fun slots(): Slots = when {
        held.panel -> Slots.SURFACE
        held.clockDefault != null -> Slots.SURFACE_SOLID_TEXT
        held.words == LookText.TINT -> Slots.SURFACE_TINT
        else -> Slots.SURFACE_TEXT
    }

    // The picks as the sheet's strip draws them: the Widgets surface with
    // them for its own style, through Material You as the sheet's are.
    private fun drawn(picked: SurfaceStyle): LookColors.Drawn {
        val resolved = Styles.resolve(held.context, styled(held.prefs(), picked)).of(SurfaceId.WIDGETS)
        val none = held.words != LookText.WORN && LookColors.textUnset(picked)
        return LookColors.Drawn(resolved.surface, resolved.text.takeUnless { none })
    }
}

// Nebula: prefs with a widget's colour picks as the Widgets surface's own
// style, through Material You as the sheet's are.
private fun styled(
    prefs: LauncherPrefs,
    picked: SurfaceStyle
): LauncherPrefs {
    val config = StyleConfig.decode(prefs.styleConfig)
    val styled = MaterialOverrides.withEdited(config.withOwn(SurfaceId.WIDGETS, true), SurfaceId.WIDGETS, picked)
    return prefs.copy(styleConfig = styled.encode())
}
