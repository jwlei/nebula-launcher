package com.supernova.launcher.data.imports

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.theme.MaterialOverrides
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceStyle
import com.supernova.launcher.ui.theme.startedFresh

// Nebula: where an imported folder window's colour goes. A folder is drawn
// in the Windows and menus style until it has a style of its own
// (StyleConfig.own), and under Material You in the colours picked over it
// (MaterialOverrides), so a colour only written beside those is never seen.
internal object FolderImportStyle {

    // paint puts the colour (and its opacity) on the folder's own style, on
    // as its Custom style switch turns it on: from what the folder is drawn
    // with now, its blur too, so nothing else about it changes. A style with
    // other colours by night takes this one by night as well: the backup
    // brings one.
    fun painted(prefs: LauncherPrefs, paint: (SurfaceStyle) -> SurfaceStyle): LauncherPrefs {
        val own = StyleConfig.decode(prefs.styleConfig).startedFresh(SurfaceId.FOLDER)
        val style = paint(MaterialOverrides.edited(own, SurfaceId.FOLDER))
        val always = style.copy(night = style.night?.copy(surface = style.surface))
        val config = MaterialOverrides.withEdited(own, SurfaceId.FOLDER, always)
        return BackdropStrength.with(prefs, SurfaceId.FOLDER, BackdropStrength.of(prefs, SurfaceId.FOLDER))
            .copy(styleConfig = config.encode())
    }
}
