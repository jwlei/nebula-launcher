package com.supernova.launcher.ui.settings

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.MaterialOverrides
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceStyle
import com.supernova.launcher.ui.theme.ThemedColors
import com.supernova.launcher.ui.theme.inMode

// Nebula: Copy from in the colour sheet: another surface's colours, opacity
// and blur, as it is drawn now, put on the one being edited. A copy, not a
// link: what it was taken from can change afterwards without it. Following
// a kind's style is what the Override switch is for.
object StyleCopy {

    // What is copied: the colours in a style's own terms, the opacity and
    // the blur apart, as each surface keeps those in its own place.
    class Look(private val colors: SurfaceStyle, val opacity: Int, val blur: Int) {
        // Onto another style: its border, corners and the like stay.
        fun onto(style: SurfaceStyle): SurfaceStyle = style.copy(
            surface = colors.surface, text = colors.text, accent = colors.accent,
            textAlpha = colors.textAlpha, accentAlpha = colors.accentAlpha, minContrast = colors.minContrast
        )
    }

    // A surface, or with group its kind's general style.
    private class Source(val surface: SurfaceId, val group: SurfaceGroup? = null)

    private val SOURCES = SurfaceGroup.entries.map { Source(it.sample, it) } + listOf(
        SurfaceId.DOCK, SurfaceId.DRAWER, SurfaceId.FOLDER, SurfaceId.POPUP, SurfaceId.CARDS,
        SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.INDEX, SurfaceId.INDEX_TILE,
        SurfaceId.LETTERS, SurfaceId.LIST_PANEL, SurfaceId.LIST_APPS
    ).map { Source(it) }

    // Not the home screen, a tint over the wallpaper, nor Settings, which
    // is solid.
    fun offeredFor(surface: SurfaceId): Boolean = surface != SurfaceId.HOME && surface != SurfaceId.SETTINGS

    // Asks what to copy from, the one being edited left out.
    fun pick(context: Context, prefs: LauncherPrefs, surface: SurfaceId, group: SurfaceGroup?, onPick: (Look) -> Unit) {
        val sources = SOURCES.filterNot { it.group == group && (group != null || it.surface == surface) }
        val names = sources.map { source ->
            source.group?.let { context.getString(R.string.style_copy_general, context.getString(EnumLabels.of(it))) }
                ?: context.getString(EnumLabels.of(source.surface))
        }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.style_copy)
            .setItems(names.toTypedArray()) { _, which -> onPick(look(context, prefs, sources[which])) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun look(context: Context, prefs: LauncherPrefs, source: Source): Look {
        val config = StyleConfig.decode(prefs.styleConfig)
            .let { if (source.group != null) it.withOwn(source.surface, false) else it }
        val shown = prefs.copy(styleConfig = config.encode())
        val worn = MaterialOverrides.worn(config, source.surface).inMode(ThemedColors.isNight(context))
        return Look(
            colors(worn, Styles.resolve(context, shown).of(source.surface)),
            SurfaceOpacity.percent(context, shown, source.surface),
            source.group?.let { BackdropStrength.of(shown, it) } ?: BackdropStrength.of(shown, source.surface)
        )
    }

    // The style's colours, those it leaves to the surface's default as they
    // are drawn: another surface's default is another colour. A tone of the
    // palette stays one, and follows it.
    internal fun colors(style: SurfaceStyle, drawn: ResolvedSurface): SurfaceStyle = SurfaceStyle(
        surface = style.surface.or(drawn.surface),
        text = style.text.or(drawn.text),
        accent = style.accent.or(drawn.accent),
        textAlpha = style.textAlpha,
        accentAlpha = style.accentAlpha,
        minContrast = style.minContrast
    )

    private fun ColorSpec.or(color: Int): ColorSpec =
        if (isDefault) ColorSpec(fixed = HexColor.format(color, withAlpha = false)) else this
}
