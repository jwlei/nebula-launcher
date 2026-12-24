package com.supernova.launcher.ui.theme

// Nebula: a folder's corners, set on the Folders page, are its shape and no
// theme's: a preset written from its file keeps the phone's (ColorPresets),
// as Nebula's own does (PlainLook.writes), and a preset is told from the
// user's own look without them.
internal object FolderCorners {

    // The preset's styles with the phone's folder corners. A file that sets
    // its own brings them with a pick (corners), not with Reset all colors.
    fun carried(styles: StyleConfig, phone: List<Float>?, corners: Boolean): StyleConfig {
        val folder = styles.styleFor(SurfaceId.FOLDER)
        if (corners && folder.cornerRadii != null) return styles
        return styles.with(SurfaceId.FOLDER, folder.copy(cornerRadii = phone))
    }

    fun without(styles: StyleConfig): StyleConfig =
        styles.with(SurfaceId.FOLDER, styles.styleFor(SurfaceId.FOLDER).copy(cornerRadii = null))
}
