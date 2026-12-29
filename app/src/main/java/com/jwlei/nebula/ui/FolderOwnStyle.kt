package com.jwlei.nebula.ui

import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.ui.theme.MaterialOverrides
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceStyle
import com.jwlei.nebula.ui.theme.editedIn
import com.jwlei.nebula.ui.theme.inMode

// Nebula: a folder with a style of its own (FolderLook.style) is drawn as if
// it were the Folder style: the prefs it resolves with carry it in its place,
// so everything that reads the Folder style needs nothing else.
//
// A folder can have four parts of its own (F2): its colours (with opacity and
// blur), corner radius, border, and border's colour. One it doesn't have
// follows the Folders page's. A style stored whole before the parts came apart
// (the colour sheet's) has the first three.
//
// The border's colour is set apart from the other colours: the Folders page
// keeps one by day and one by night (ModeColors), and one picked over
// Material You elsewhere (StyleConfig.over), and the folder's own colours
// would take all three with them. A folder's own is one, for both modes.
object FolderOwnStyle {

    fun prefs(prefs: LauncherPrefs, look: FolderLook): LauncherPrefs {
        val own = look.style ?: return prefs
        val page = StyleConfig.decode(prefs.colors.styleConfig)
        // Started from the style the Folders page draws with: the Windows
        // theme's while it follows that, not one it kept from before.
        val config = page.withOwn(SurfaceId.FOLDER, true, fresh = true)
        val merged = over(config.styleFor(SurfaceId.FOLDER), own)
        // Colours of its own go through Material You's, as the colour
        // sheet's do; a shape or border alone leaves those as they are.
        val styled = if (hasColors(own)) {
            MaterialOverrides.withEdited(config, SurfaceId.FOLDER, merged)
        } else {
            config.with(SurfaceId.FOLDER, merged)
        }
        val drawn = MaterialOverrides.worn(page, SurfaceId.FOLDER)
        val day = own.borderColor ?: drawn.inMode(false).borderColor
        val night = own.borderColor ?: drawn.inMode(true).borderColor
        return prefs.withColors { copy(styleConfig = withBorderColors(styled, day, night).encode()) }
    }

    // The folder's border colour by day and by night, where the Folder style
    // keeps it: with Material You on, with the colours picked over it.
    internal fun withBorderColors(config: StyleConfig, day: String?, night: String?): StyleConfig {
        val style = MaterialOverrides.edited(config, SurfaceId.FOLDER)
        val byDay = style.editedIn(false, style.inMode(false).copy(borderColor = day))
        val both = byDay.editedIn(true, byDay.inMode(true).copy(borderColor = night))
        return MaterialOverrides.withEdited(config, SurfaceId.FOLDER, both)
    }

    // Its blur, for the card's plate, which reads the shared one otherwise;
    // null for the Folder style's.
    fun blur(look: FolderLook): Int? = look.style?.blur

    // The page's style with the folder's own parts over it.
    fun over(page: SurfaceStyle, own: SurfaceStyle): SurfaceStyle {
        val colored = if (hasColors(own)) withColors(page, own) else page
        return colored.copy(
            cornerRadii = own.cornerRadii ?: page.cornerRadii,
            borderWidth = if (own.borderWidth != null) own.borderWidth else page.borderWidth,
            borderColor = own.borderColor ?: page.borderColor,
            borderSides = if (own.borderWidth != null) own.borderSides else page.borderSides,
            borderType = if (own.borderWidth != null) own.borderType else page.borderType
        )
    }

    fun hasColors(own: SurfaceStyle): Boolean = !colorsOf(own).isEmpty()

    // into with the colours (opacity and blur too) of from.
    fun withColors(into: SurfaceStyle, from: SurfaceStyle): SurfaceStyle = into.copy(
        surface = from.surface, text = from.text, accent = from.accent, alpha = from.alpha,
        minContrast = from.minContrast, textAlpha = from.textAlpha, accentAlpha = from.accentAlpha,
        blur = from.blur, night = from.night
    )

    // Only the colours of a style; empty when it has none of its own.
    fun colorsOf(style: SurfaceStyle): SurfaceStyle = withColors(SurfaceStyle(), style)

    // A style with no part of its own is none.
    fun orNull(style: SurfaceStyle): SurfaceStyle? = style.takeUnless { it.isEmpty() }
}
