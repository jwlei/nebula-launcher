package com.supernova.launcher.ui

import android.content.Context
import android.content.res.Configuration
import android.util.TypedValue
import android.view.ContextThemeWrapper
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.CustomAccent
import com.google.android.material.R.attr as MaterialAttr

// Nebula: a context whose colours are the settings pages' (PickerLook), for
// the sheets laid out with the app's own colour resources: one opened and
// inflated with it is a settings sheet, wherever it opens, and its layout
// stays as it was. Only this context's resources are rewritten; the
// activity under it keeps its own. Before Android 11, which can't rewrite
// them, it is the context as it came.
object SettingsContext {

    fun of(context: Context, prefs: LauncherPrefs): Context {
        val look = PickerLook.of(context, prefs)
        // Already so for one sheet opened from another.
        val dressed = (if (wears(context, look)) null else rewritten(context, look)) ?: return context
        // Material's own overlay came with the colours; the app's theme goes
        // back over it, as in AccentTheme.
        dressed.theme.applyStyle(R.style.Theme_Supernova, true)
        dressed.theme.applyStyle(R.style.ThemeOverlay_Supernova_Custom, true)
        if (drawsDims(context)) DialogDims.drawDims(dressed.theme)
        return dressed
    }

    private fun wears(context: Context, look: PickerLook): Boolean =
        context.getColor(R.color.raised) == look.page && context.getColor(R.color.textPrimary) == look.ink

    // The whole configuration, so a mode or a language set for the app
    // carries over (as WidgetPickerSheet.readableContext): Material's own
    // wrapper (wrapContextIfPossible) goes back to the phone's.
    private fun rewritten(context: Context, look: PickerLook): Context? {
        val own = Dressed(context)
        own.applyOverrideConfiguration(Configuration(context.resources.configuration))
        return own.takeIf { CustomAccent.override(it, colors(look) + CustomAccent.accentColors(context, look.accent)) }
    }

    // A context in the settings pages' colours: a menu opened from a sheet
    // in it is a settings menu (MenuPlate.inSettings), solid, with no popup
    // gradient picked for the wallpaper.
    class Dressed(base: Context) : ContextThemeWrapper(base, R.style.Theme_Supernova)

    // What the sheets' layouts and styles name.
    private fun colors(look: PickerLook): Map<Int, Int> = mapOf(
        R.color.raised to look.page,
        // The page a sheet laid out as a settings page stands on (bg_sheet_page).
        R.color.background to look.page,
        R.color.surface to look.card,
        R.color.settingsPickerTile to look.card,
        R.color.settingsPillBg to look.card,
        R.color.textPrimary to look.ink,
        R.color.textSecondary to look.muted
    )

    private fun drawsDims(context: Context): Boolean {
        val value = TypedValue()
        return context.theme.resolveAttribute(MaterialAttr.bottomSheetDialogTheme, value, true) &&
            value.resourceId == R.style.ThemeOverlay_Supernova_BottomSheet_DrawnDim
    }
}
