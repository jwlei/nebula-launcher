package com.supernova.launcher.ui

import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.MaterialOverrides
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceStyle

// Nebula: a folder with a style of its own (FolderLook.style) is drawn as if
// it were the Folder style: the prefs it resolves with carry it in its
// place, so everything that reads the Folder style (the card, its text, its
// border, the colour sheet's preview) needs nothing else.
//
// The style holds three parts a folder can have its own of apart (F2): its
// colours (with opacity and blur), its corner radius, and its border. A
// part it doesn't have follows the Folders page's. A style stored whole
// before the parts came apart (the colour sheet's) has all three.
object FolderOwnStyle {

    fun prefs(prefs: LauncherPrefs, look: FolderLook): LauncherPrefs {
        val own = look.style ?: return prefs
        val config = StyleConfig.decode(prefs.styleConfig).withOwn(SurfaceId.FOLDER, true)
        val merged = over(config.styleFor(SurfaceId.FOLDER), own)
        // Colours of its own go through Material You's, as the colour
        // sheet's do; a shape or border alone leaves those as they are.
        val styled = if (hasColors(own)) {
            MaterialOverrides.withEdited(config, SurfaceId.FOLDER, merged)
        } else {
            config.with(SurfaceId.FOLDER, merged)
        }
        return prefs.copy(styleConfig = styled.encode())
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
            borderColor = if (own.borderWidth != null) own.borderColor else page.borderColor,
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
